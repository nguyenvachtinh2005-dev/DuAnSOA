const pool = require('../config/database');

const bookingClient = require('../clients/bookingClient');
const assignmentClient = require('../clients/assignmentClient');

const { AppError } = require('../middleware/errorMiddleware');

const sameId = (a, b) => String(a) === String(b);

const SELECT_RECORD = `
    SELECT
        cs.*,
        b.customer_id,
        b.booking_status,
        b.scheduled_start,
        b.scheduled_end,
        cp.user_id AS caregiver_user_id,
        up.full_name AS caregiver_name,
        cr.full_name AS recipient_name,
        s.name AS service_name
    FROM care_sessions cs
    JOIN bookings b
        ON b.id = cs.booking_id
    JOIN caregiver_profiles cp
        ON cp.id = cs.caregiver_id
    LEFT JOIN user_profiles up
        ON up.user_id = cp.user_id
    LEFT JOIN care_recipients cr
        ON cr.id = b.recipient_id
    LEFT JOIN care_services s
        ON s.id = b.care_service_id
`;

function getAccessCondition(user) {
    if (user.role === 'ADMIN') {
        return {
            condition: '1 = 1',
            params: []
        };
    }

    if (user.role === 'CAREGIVER') {
        return {
            condition: 'cp.user_id = ?',
            params: [user.userId]
        };
    }

    if (user.role === 'CUSTOMER') {
        return {
            condition: 'b.customer_id = ?',
            params: [user.userId]
        };
    }

    throw new AppError('Không có quyền truy cập.', 403);
}

// Lấy danh sách hồ sơ chăm sóc
async function getRecords(user, filters = {}) {
    const access = getAccessCondition(user);

    let sql = `
        ${SELECT_RECORD}
        WHERE ${access.condition}
    `;

    const params = [...access.params];

    if (filters.booking_id !== undefined) {
        if (!/^[1-9]\d*$/.test(String(filters.booking_id))) {
            throw new AppError('booking_id không hợp lệ.');
        }

        sql += ' AND cs.booking_id = ?';
        params.push(filters.booking_id);
    }

    if (filters.confirmation !== undefined) {
        if (!['0', '1'].includes(String(filters.confirmation))) {
            throw new AppError('confirmation phải là 0 hoặc 1.');
        }

        sql += ' AND cs.customer_confirmation = ?';
        params.push(Number(filters.confirmation));
    }

    sql += ' ORDER BY cs.created_at DESC, cs.id DESC';

    const [rows] = await pool.execute(sql, params);

    return rows;
}

// Lấy chi tiết hồ sơ
async function getRecordById(id, user, db = pool) {
    const access = getAccessCondition(user);

    const [rows] = await db.execute(
        `
        ${SELECT_RECORD}
        WHERE cs.id = ?
          AND ${access.condition}
        LIMIT 1
        `,
        [id, ...access.params]
    );

    if (!rows.length) {
        throw new AppError(
            'Không tìm thấy hồ sơ hoặc bạn không có quyền truy cập.',
            404
        );
    }

    return rows[0];
}

// Tạo hồ sơ chăm sóc
async function createRecord(data, user, token) {

    // Gọi REST API sang Worker Coordination Service
    const assignment = await assignmentClient.getAssignmentById(
        data.assignment_id,
        token
    );

    if (!sameId(assignment.caregiver_user_id, user.userId)) {
        throw new AppError(
            'Phân công không thuộc về bạn.',
            403
        );
    }

    if (assignment.assignment_status !== 'ACCEPTED') {
        throw new AppError(
            'Phân công chưa được chấp nhận.'
        );
    }

    if (assignment.booking_status !== 'IN_PROGRESS') {
        throw new AppError(
            'Booking phải ở trạng thái IN_PROGRESS.'
        );
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        // Kiểm tra lại trạng thái trong transaction
        // nhằm hạn chế thay đổi dữ liệu đồng thời.
        const [assignments] = await connection.execute(
            `
            SELECT
                ba.id,
                ba.booking_id,
                ba.caregiver_id,
                ba.assignment_status,
                b.booking_status,
                cp.user_id AS caregiver_user_id
            FROM booking_assignments ba
            JOIN bookings b
                ON b.id = ba.booking_id
            JOIN caregiver_profiles cp
                ON cp.id = ba.caregiver_id
            WHERE ba.id = ?
            FOR UPDATE
            `,
            [data.assignment_id]
        );

        const current = assignments[0];

        if (
            !current
            || !sameId(current.caregiver_user_id, user.userId)
            || !sameId(current.booking_id, assignment.booking_id)
            || !sameId(current.caregiver_id, assignment.caregiver_id)
            || current.assignment_status !== 'ACCEPTED'
            || current.booking_status !== 'IN_PROGRESS'
        ) {
            throw new AppError(
                'Thông tin phân công đã thay đổi.',
                409
            );
        }

        const [existing] = await connection.execute(
            `
            SELECT id
            FROM care_sessions
            WHERE assignment_id = ?
            LIMIT 1
            `,
            [data.assignment_id]
        );

        if (existing.length) {
            throw new AppError(
                'Phân công này đã có hồ sơ chăm sóc.',
                409
            );
        }

        const [result] = await connection.execute(
            `
            INSERT INTO care_sessions (
                booking_id,
                assignment_id,
                caregiver_id,
                actual_start,
                actual_end,
                care_content,
                health_condition,
                caregiver_note,
                customer_confirmation
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)
            `,
            [
                current.booking_id,
                current.id,
                current.caregiver_id,
                data.actual_start,
                data.actual_end,
                data.care_content.trim(),
                data.health_condition ?? null,
                data.caregiver_note ?? null
            ]
        );

        const record = await getRecordById(
            result.insertId,
            user,
            connection
        );

        await connection.commit();

        return record;

    } catch (error) {
        await connection.rollback();
        throw error;
    } finally {
        connection.release();
    }
}

// Cập nhật hồ sơ chăm sóc
async function updateRecord(id, data, user, token) {

    const record = await getRecordById(id, user);

    // Kiểm tra phân công thông qua REST API
    const assignment = await assignmentClient.getAssignmentById(
        record.assignment_id,
        token
    );

    if (
        !sameId(assignment.caregiver_user_id, user.userId)
        || assignment.assignment_status !== 'ACCEPTED'
        || !['IN_PROGRESS', 'COMPLETED'].includes(
            assignment.booking_status
        )
    ) {
        throw new AppError(
            'Phân công không còn hợp lệ.',
            409
        );
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        const [rows] = await connection.execute(
            `
            SELECT
                cs.*,
                cp.user_id AS caregiver_user_id,
                ba.assignment_status,
                b.booking_status
            FROM care_sessions cs
            JOIN caregiver_profiles cp
                ON cp.id = cs.caregiver_id
            JOIN booking_assignments ba
                ON ba.id = cs.assignment_id
            JOIN bookings b
                ON b.id = cs.booking_id
            WHERE cs.id = ?
            FOR UPDATE
            `,
            [id]
        );

        const current = rows[0];

        if (!current
            || !sameId(current.caregiver_user_id, user.userId)) {

            throw new AppError('Không có quyền cập nhật.', 403);
        }

        if (Number(current.customer_confirmation) === 1) {
            throw new AppError(
                'Hồ sơ đã được khách hàng xác nhận.',
                409
            );
        }

        if (
            current.assignment_status !== 'ACCEPTED'
            || !['IN_PROGRESS', 'COMPLETED'].includes(
                current.booking_status
            )
        ) {
            throw new AppError(
                'Trạng thái công việc không còn hợp lệ.',
                409
            );
        }

        const start = data.actual_start ?? current.actual_start;
        const end = data.actual_end ?? current.actual_end;

        if (start && end && end < start) {
            throw new AppError(
                'Thời gian kết thúc không hợp lệ.'
            );
        }

        const fields = [
            'actual_start',
            'actual_end',
            'care_content',
            'health_condition',
            'caregiver_note'
        ];

        const updates = [];
        const params = [];

        for (const field of fields) {
            if (data[field] !== undefined) {
                updates.push(`${field} = ?`);

                params.push(
                    field === 'care_content'
                        ? data[field].trim()
                        : data[field]
                );
            }
        }

        if (!updates.length) {
            throw new AppError(
                'Không có dữ liệu cần cập nhật.'
            );
        }

        params.push(id);

        await connection.execute(
            `
            UPDATE care_sessions
            SET ${updates.join(', ')}
            WHERE id = ?
            `,
            params
        );

        const updated = await getRecordById(
            id,
            user,
            connection
        );

        await connection.commit();

        return updated;

    } catch (error) {
        await connection.rollback();
        throw error;
    } finally {
        connection.release();
    }
}

// Khách hàng xác nhận hồ sơ chăm sóc
async function confirmRecord(id, user, token) {

    const record = await getRecordById(id, user);

    // Gọi REST API sang Booking Service
    const booking = await bookingClient.getBookingById(
        record.booking_id,
        token
    );

    if (!sameId(booking.customer_id, user.userId)) {
        throw new AppError(
            'Booking không thuộc về bạn.',
            403
        );
    }

    if (!['IN_PROGRESS', 'COMPLETED'].includes(
        booking.booking_status
    )) {
        throw new AppError(
            'Trạng thái booking không cho phép xác nhận.'
        );
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        const [rows] = await connection.execute(
            `
            SELECT
                cs.*,
                b.customer_id,
                b.booking_status,
                ba.assignment_status
            FROM care_sessions cs
            JOIN bookings b
                ON b.id = cs.booking_id
            JOIN booking_assignments ba
                ON ba.id = cs.assignment_id
            WHERE cs.id = ?
            FOR UPDATE
            `,
            [id]
        );

        const current = rows[0];

        if (!current || !sameId(current.customer_id, user.userId)) {
            throw new AppError(
                'Không có quyền xác nhận hồ sơ.',
                403
            );
        }

        if (
            !['IN_PROGRESS', 'COMPLETED'].includes(
                current.booking_status
            )
            || current.assignment_status !== 'ACCEPTED'
        ) {
            throw new AppError(
                'Trạng thái công việc không cho phép xác nhận.',
                409
            );
        }

        if (!current.actual_start || !current.actual_end) {
            throw new AppError(
                'Hồ sơ chưa có đầy đủ thời gian chăm sóc.'
            );
        }

        if (Number(current.customer_confirmation) === 1) {
            throw new AppError(
                'Hồ sơ đã được xác nhận trước đó.',
                409
            );
        }

        await connection.execute(
            `
            UPDATE care_sessions
            SET customer_confirmation = 1
            WHERE id = ?
            `,
            [id]
        );

        const confirmed = await getRecordById(
            id,
            user,
            connection
        );

        await connection.commit();

        return confirmed;

    } catch (error) {
        await connection.rollback();
        throw error;
    } finally {
        connection.release();
    }
}

module.exports = {
    getRecords,
    getRecordById,
    createRecord,
    updateRecord,
    confirmRecord
};