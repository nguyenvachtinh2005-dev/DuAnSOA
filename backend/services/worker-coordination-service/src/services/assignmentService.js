
const pool = require('../config/database');

function createError(message, statusCode = 400) {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
}

async function notifyCaregiver(connection, userId, type, referenceId, title, message) {
    await connection.execute(
        `INSERT INTO notifications (user_id, notification_type, title, message, reference_type, reference_id)
         VALUES (?, ?, ?, ?, ?, ?)`,
        [userId, type, title, message, type, referenceId]
    );
}

// Tạo phân công người chăm sóc
async function createAssignment(data, adminId) {
    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        // Kiểm tra booking
        const [bookings] = await connection.execute(
            `SELECT b.*, a.province, a.district
             FROM bookings b
             JOIN user_addresses a ON a.id = b.address_id
             WHERE b.id = ?
             FOR UPDATE`,
            [data.booking_id]
        );

        if (!bookings.length) {
            throw createError('Không tìm thấy booking.', 404);
        }

        const booking = bookings[0];

        if (booking.booking_status !== 'PENDING') {
            throw createError(
                'Chỉ có thể phân công booking đang ở trạng thái PENDING.'
            );
        }

        // Kiểm tra người chăm sóc
        const [caregivers] = await connection.execute(
            `SELECT cp.id, cp.user_id, cp.verification_status,
                    uc.account_status
             FROM caregiver_profiles cp
             JOIN user_credentials uc ON uc.id = cp.user_id
             WHERE cp.id = ?
             FOR UPDATE`,
            [data.caregiver_id]
        );

        if (!caregivers.length) {
            throw createError('Không tìm thấy người chăm sóc.', 404);
        }

        const caregiver = caregivers[0];

        if (caregiver.verification_status !== 'APPROVED') {
            throw createError(
                'Người chăm sóc chưa được xác minh hoặc chưa được duyệt.'
            );
        }

        if (caregiver.account_status !== 'ACTIVE') {
            throw createError('Tài khoản người chăm sóc không hoạt động.');
        }

        // Kiểm tra dịch vụ người chăm sóc đăng ký
        const [services] = await connection.execute(
            `SELECT id
             FROM caregiver_services
             WHERE caregiver_id = ?
               AND care_service_id = ?`,
            [data.caregiver_id, booking.care_service_id]
        );

        if (!services.length) {
            throw createError(
                'Người chăm sóc chưa đăng ký cung cấp dịch vụ này.'
            );
        }

        // Kiểm tra khu vực hoạt động
        const [areas] = await connection.execute(
            `SELECT id
             FROM caregiver_service_areas
             WHERE caregiver_id = ?
               AND province = ?
               AND (district IS NULL OR district = ?)
             LIMIT 1`,
            [
                data.caregiver_id,
                booking.province,
                booking.district
            ]
        );

        if (!areas.length) {
            throw createError(
                'Người chăm sóc không hoạt động tại khu vực của booking.'
            );
        }

        // Kiểm tra lịch làm việc
        const [schedules] = await connection.execute(
            `SELECT id
             FROM caregiver_schedules
             WHERE caregiver_id = ?
               AND work_date = DATE(?)
               AND schedule_status = 'AVAILABLE'
               AND TIMESTAMP(work_date, start_time) <= ?
               AND TIMESTAMP(work_date, end_time) >= ?
             LIMIT 1`,
            [
                data.caregiver_id,
                booking.scheduled_start,
                booking.scheduled_start,
                booking.scheduled_end
            ]
        );

        if (!schedules.length) {
            throw createError(
                'Người chăm sóc không có lịch trống phù hợp với booking.'
            );
        }

        // Kiểm tra trùng lịch phân công
        const [conflicts] = await connection.execute(
            `SELECT ba.id
             FROM booking_assignments ba
             JOIN bookings b ON b.id = ba.booking_id
             WHERE ba.caregiver_id = ?
               AND ba.assignment_status IN ('ASSIGNED', 'ACCEPTED')
               AND b.booking_status NOT IN ('CANCELLED', 'COMPLETED')
               AND b.scheduled_start < ?
               AND b.scheduled_end > ?
             LIMIT 1`,
            [
                data.caregiver_id,
                booking.scheduled_end,
                booking.scheduled_start
            ]
        );

        if (conflicts.length) {
            throw createError(
                'Người chăm sóc đã có lịch được phân công trùng thời gian.'
            );
        }

        // Kiểm tra booking đã được phân công hay chưa
        const [existing] = await connection.execute(
            `SELECT id
             FROM booking_assignments
             WHERE booking_id = ?
               AND assignment_status IN ('ASSIGNED', 'ACCEPTED')
             LIMIT 1
             FOR UPDATE`,
            [data.booking_id]
        );

        if (existing.length) {
            throw createError(
                'Booking này đã có người chăm sóc được phân công.'
            );
        }

        // Tạo phân công
        const [result] = await connection.execute(
            `INSERT INTO booking_assignments
                (booking_id, caregiver_id, assigned_by,
                 assignment_status, note)
             VALUES (?, ?, ?, 'ASSIGNED', ?)`,
            [
                data.booking_id,
                data.caregiver_id,
                adminId,
                data.note || null
            ]
        );

        await notifyCaregiver(connection, caregiver.user_id, 'ASSIGNMENT', result.insertId,
            'Lời mời chăm sóc mới', 'Bạn có lời mời chăm sóc cần phản hồi.');
        const assignment = await getAssignmentById(result.insertId, connection);
        await connection.commit();
        return assignment;

    } catch (error) {
        await connection.rollback();
        throw error;
    } finally {
        connection.release();
    }
}

// Lấy chi tiết phân công
async function getAssignmentById(id, executor = pool) {
    const [rows] = await executor.execute(
        `SELECT
            ba.id,
            ba.booking_id,
            ba.caregiver_id,
            ba.assigned_by,
            ba.assignment_status,
            ba.assigned_at,
            ba.responded_at,
            ba.note,
            cp.user_id AS caregiver_user_id,
            COALESCE(up.full_name, uc.email) AS caregiver_name,
            uc.email AS caregiver_email,
            b.customer_id,
            b.scheduled_start,
            b.scheduled_end,
            b.booking_status,
            cs.name AS service_name
         FROM booking_assignments ba
         JOIN caregiver_profiles cp ON cp.id = ba.caregiver_id
         LEFT JOIN user_profiles up ON up.user_id = cp.user_id
         JOIN user_credentials uc ON uc.id = cp.user_id
         JOIN bookings b ON b.id = ba.booking_id
         JOIN care_services cs ON cs.id = b.care_service_id
         WHERE ba.id = ?`,
        [id]
    );

    return rows[0] || null;
}

// Lấy danh sách phân công
async function getAssignments(user) {
    let sql = `
        SELECT
            ba.id,
            ba.booking_id,
            ba.caregiver_id,
            ba.assigned_by,
            ba.assignment_status,
            ba.assigned_at,
            ba.responded_at,
            ba.note,
            cp.user_id AS caregiver_user_id,
            COALESCE(up.full_name, uc.email) AS caregiver_name,
            uc.email AS caregiver_email,
            b.customer_id,
            b.scheduled_start,
            b.scheduled_end,
            b.booking_status,
            cs.name AS service_name
        FROM booking_assignments ba
        JOIN caregiver_profiles cp ON cp.id = ba.caregiver_id
        LEFT JOIN user_profiles up ON up.user_id = cp.user_id
        JOIN user_credentials uc ON uc.id = cp.user_id
        JOIN bookings b ON b.id = ba.booking_id
        JOIN care_services cs ON cs.id = b.care_service_id
        WHERE 1 = 1
    `;

    const params = [];

    // Caregiver chỉ xem phân công của chính mình
    if (user.role === 'CAREGIVER') {
        const [caregivers] = await pool.execute(
            `SELECT id
             FROM caregiver_profiles
             WHERE user_id = ?`,
            [user.id]
        );

        if (!caregivers.length) {
            return [];
        }

        sql += ' AND ba.caregiver_id = ?';
        params.push(caregivers[0].id);
    }

    // Admin xem tất cả và có thể lọc
    if (user.role === 'ADMIN') {
        if (user.booking_id) {
            sql += ' AND ba.booking_id = ?';
            params.push(user.booking_id);
        }

        if (user.assignment_status) {
            sql += ' AND ba.assignment_status = ?';
            params.push(user.assignment_status);
        }
    }

    sql += ' ORDER BY ba.assigned_at DESC';

    const [rows] = await pool.execute(sql, params);

    return rows;
}

async function withLockedAssignment(id, operation) {
    const [references] = await pool.execute(
        'SELECT booking_id, caregiver_id FROM booking_assignments WHERE id = ?', [id]
    );
    const reference = references[0];
    if (!reference) throw createError('Không tìm thấy phân công.', 404);

    const connection = await pool.getConnection();
    try {
        await connection.beginTransaction();
        const [bookings] = await connection.execute('SELECT * FROM bookings WHERE id = ? FOR UPDATE', [reference.booking_id]);
        const [caregivers] = await connection.execute(
            'SELECT id, user_id FROM caregiver_profiles WHERE id = ? FOR UPDATE', [reference.caregiver_id]
        );
        const [assignments] = await connection.execute(
            'SELECT * FROM booking_assignments WHERE id = ? FOR UPDATE', [id]
        );
        if (!bookings.length || !caregivers.length || !assignments.length) {
            throw createError('Không tìm thấy ca hoặc người chăm sóc của phân công.', 404);
        }
        await operation(connection, bookings[0], caregivers[0], assignments[0]);
        const result = await getAssignmentById(id, connection);
        await connection.commit();
        return result;
    } catch (error) {
        await connection.rollback();
        throw error;
    } finally {
        connection.release();
    }
}

async function setBookingStatus(connection, booking, status, userId, note) {
    await connection.execute('UPDATE bookings SET booking_status = ? WHERE id = ?', [status, booking.id]);
    await connection.execute(
        `INSERT INTO booking_status_history (booking_id, old_status, new_status, changed_by, note)
         VALUES (?, ?, ?, ?, ?)`,
        [booking.id, booking.booking_status, status, userId, note || null]
    );
}

async function respondAssignment(id, caregiverUserId, status, note) {
    return withLockedAssignment(id, async (connection, booking, caregiver, assignment) => {
        if (Number(caregiver.user_id) !== Number(caregiverUserId)) {
            throw createError('Bạn không có quyền phản hồi phân công này.', 403);
        }
        if (assignment.assignment_status !== 'ASSIGNED' || booking.booking_status !== 'PENDING') {
            throw createError('Ca không còn ở trạng thái chờ phản hồi.', 409);
        }

        if (status === 'ACCEPTED') {
            const [window] = await connection.execute(
                `SELECT id FROM caregiver_schedules
                 WHERE caregiver_id = ? AND schedule_status = 'AVAILABLE'
                   AND work_date = DATE(?)
                   AND TIMESTAMP(work_date, start_time) <= ?
                   AND TIMESTAMP(work_date, end_time) >= ?
                 LIMIT 1`,
                [caregiver.id, booking.scheduled_start, booking.scheduled_start, booking.scheduled_end]
            );
            if (!window.length) throw createError('Khung giờ nhận ca không còn sẵn sàng.', 409);

            const [conflicts] = await connection.execute(
                `SELECT a.id FROM booking_assignments a JOIN bookings b ON b.id = a.booking_id
                 WHERE a.caregiver_id = ? AND a.id <> ? AND a.assignment_status = 'ACCEPTED'
                   AND b.booking_status IN ('PENDING', 'CONFIRMED', 'IN_PROGRESS')
                   AND b.scheduled_start < ? AND b.scheduled_end > ? LIMIT 1`,
                [caregiver.id, id, booking.scheduled_end, booking.scheduled_start]
            );
            if (conflicts.length) throw createError('Khung giờ trùng với ca đã xác nhận.', 409);
            await setBookingStatus(connection, booking, 'CONFIRMED', caregiverUserId, note);
            await notifyCaregiver(connection, caregiverUserId, 'BOOKING', booking.id,
                'Ca chăm sóc đã xác nhận', 'Ca bạn vừa nhận đã được xác nhận.');
        }

        await connection.execute(
            `UPDATE booking_assignments
             SET assignment_status = ?, responded_at = NOW(), note = COALESCE(?, note)
             WHERE id = ?`,
            [status, note?.trim() || null, id]
        );
    });
}

async function updateProgress(id, caregiverUserId, progress) {
    return withLockedAssignment(id, async (connection, booking, caregiver, assignment) => {
        if (Number(caregiver.user_id) !== Number(caregiverUserId)) {
            throw createError('Bạn không có quyền cập nhật ca chăm sóc này.', 403);
        }
        const nextStatus = { PENDING: 'IN_PROGRESS', CONFIRMED: 'IN_PROGRESS', IN_PROGRESS: 'COMPLETED' }[booking.booking_status];
        if (assignment.assignment_status !== 'ACCEPTED' || nextStatus !== progress.status) {
            throw createError('Không thể chuyển trạng thái ca chăm sóc ở bước này.', 409);
        }
        if (booking.booking_status === 'PENDING') {
            await setBookingStatus(connection, booking, 'CONFIRMED', caregiverUserId, null);
            booking.booking_status = 'CONFIRMED';
        }

        if (progress.status === 'COMPLETED') {
            await connection.execute(
                `INSERT INTO care_sessions
                    (booking_id, assignment_id, caregiver_id, actual_start, actual_end,
                     care_content, health_condition, caregiver_note)
                 VALUES (?, ?, ?, (SELECT changed_at FROM booking_status_history
                    WHERE booking_id = ? AND new_status = 'IN_PROGRESS'
                    ORDER BY id DESC LIMIT 1), NOW(), ?, ?, ?)`,
                [booking.id, id, caregiver.id, booking.id, progress.careContent,
                    progress.healthCondition, progress.caregiverNote]
            );
        }
        await setBookingStatus(connection, booking, progress.status, caregiverUserId, null);
        const completed = progress.status === 'COMPLETED';
        await notifyCaregiver(connection, caregiverUserId, 'BOOKING', booking.id,
            completed ? 'Ca chăm sóc đã hoàn thành' : 'Ca chăm sóc đang thực hiện',
            completed ? 'Kết quả chăm sóc của bạn đã được lưu.' : 'Ca chăm sóc đã chuyển sang đang thực hiện.');
    });
}

async function cancelAssignment(id, adminId, note) {
    return withLockedAssignment(id, async (connection, booking, caregiver, assignment) => {
        if (!['ASSIGNED', 'ACCEPTED'].includes(assignment.assignment_status) ||
            !['PENDING', 'CONFIRMED', 'CANCELLED'].includes(booking.booking_status)) {
            throw createError('Không thể hủy phân công ở trạng thái hiện tại.', 409);
        }
        await connection.execute(
            `UPDATE booking_assignments
             SET assignment_status = 'CANCELLED', responded_at = NOW(), note = COALESCE(?, note)
             WHERE id = ?`,
            [note?.trim() || null, id]
        );
        if (assignment.assignment_status === 'ACCEPTED' && booking.booking_status === 'CONFIRMED') {
            await setBookingStatus(connection, booking, 'PENDING', adminId, note);
        }
        await notifyCaregiver(connection, caregiver.user_id, 'ASSIGNMENT', id,
            'Phân công đã hủy', 'Một phân công chăm sóc của bạn đã bị hủy.');
    });
}

module.exports = {
    createAssignment,
    getAssignmentById,
    getAssignments,
    respondAssignment,
    updateProgress,
    cancelAssignment
};
