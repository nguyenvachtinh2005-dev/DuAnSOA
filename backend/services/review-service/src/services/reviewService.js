const pool = require('../config/database');

const bookingClient = require('../clients/bookingClient');
const assignmentClient = require('../clients/assignmentClient');
const careRecordClient = require('../clients/careRecordClient');

function createError(message, statusCode = 400) {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
}

const REVIEW_SELECT = `
    SELECT
        r.id,
        r.booking_id,
        r.customer_id,
        r.caregiver_id,
        r.rating,
        r.comment,
        r.created_at,
        r.updated_at,

        up.full_name AS customer_name,

        cp.user_id AS caregiver_user_id,

        COALESCE(
            cup.full_name,
            uc.email
        ) AS caregiver_name,

        b.booking_status,
        cs.name AS service_name

    FROM reviews r

    LEFT JOIN user_profiles up
        ON r.customer_id = up.user_id

    LEFT JOIN caregiver_profiles cp
        ON r.caregiver_id = cp.id

    LEFT JOIN user_profiles cup
        ON cp.user_id = cup.user_id

    LEFT JOIN user_credentials uc
        ON cp.user_id = uc.id

    LEFT JOIN bookings b
        ON r.booking_id = b.id

    LEFT JOIN care_services cs
        ON b.care_service_id = cs.id
`;


// 1. Lấy chi tiết đánh giá

async function getReviewById(
    reviewId,
    user,
    db = pool
) {
    const [rows] = await db.execute(
        `${REVIEW_SELECT} WHERE r.id = ?`,
        [reviewId]
    );

    if (rows.length === 0) {
        throw createError(
            'Không tìm thấy đánh giá.',
            404
        );
    }

    const review = rows[0];

    if (
        user.role === 'CUSTOMER'
        && String(review.customer_id)
            !== String(user.userId)
    ) {
        throw createError(
            'Bạn không có quyền xem đánh giá này.',
            403
        );
    }

    if (
        user.role === 'CAREGIVER'
        && String(review.caregiver_user_id)
            !== String(user.userId)
    ) {
        throw createError(
            'Bạn không có quyền xem đánh giá này.',
            403
        );
    }

    return review;
}


// 2. CUSTOMER tạo đánh giá

async function createReview(data, user, token) {
    const {
        booking_id,
        rating,
        comment
    } = data;

    // Gọi Booking Service.

    const booking = await bookingClient.getBookingById(
        booking_id,
        token
    );

    if (
        String(booking.customer_id)
            !== String(user.userId)
    ) {
        throw createError(
            'Booking không thuộc quyền sở hữu của bạn.',
            403
        );
    }

    if (booking.booking_status !== 'COMPLETED') {
        throw createError(
            'Chỉ được đánh giá booking đã hoàn thành.'
        );
    }

    // Gọi Care Record Service.

    const records =
        await careRecordClient.getConfirmedCareRecords(
            booking_id,
            token
        );

    if (records.length === 0) {
        throw createError(
            'Bạn chưa xác nhận hồ sơ chăm sóc.'
        );
    }

    // Không tự chọn người chăm sóc nếu dữ liệu không rõ ràng.

    const caregiverIds = new Set(
        records.map(record => String(record.caregiver_id))
    );

    if (caregiverIds.size !== 1) {
        throw createError(
            'Không xác định được người chăm sóc cần đánh giá.',
            409
        );
    }

    const careRecord = records[0];

    // Gọi Worker Coordination Service.

    const assignment =
        await assignmentClient.getAssignmentById(
            careRecord.assignment_id,
            token
        );

    if (
        String(assignment.booking_id) !== String(booking_id)
        || String(assignment.caregiver_id)
            !== String(careRecord.caregiver_id)
        || assignment.assignment_status !== 'ACCEPTED'
    ) {
        throw createError(
            'Thông tin phân công không hợp lệ.'
        );
    }

    const caregiverId = assignment.caregiver_id;

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        // Kiểm tra lại booking trước khi ghi dữ liệu.

        const [bookings] = await connection.execute(
            `
            SELECT id, customer_id, booking_status
            FROM bookings
            WHERE id = ?
            FOR UPDATE
            `,
            [booking_id]
        );

        if (bookings.length === 0) {
            throw createError(
                'Không tìm thấy booking.',
                404
            );
        }

        const currentBooking = bookings[0];

        if (
            String(currentBooking.customer_id)
                !== String(user.userId)
        ) {
            throw createError(
                'Bạn không có quyền đánh giá booking này.',
                403
            );
        }

        if (
            currentBooking.booking_status !== 'COMPLETED'
        ) {
            throw createError(
                'Booking chưa hoàn thành.'
            );
        }

        // Kiểm tra lại phân công.

        const [assignments] = await connection.execute(
            `
            SELECT id
            FROM booking_assignments
            WHERE id = ?
              AND booking_id = ?
              AND caregiver_id = ?
              AND assignment_status = 'ACCEPTED'
            FOR UPDATE
            `,
            [
                careRecord.assignment_id,
                booking_id,
                caregiverId
            ]
        );

        if (assignments.length === 0) {
            throw createError(
                'Phân công không còn hợp lệ.'
            );
        }

        // Kiểm tra hồ sơ chăm sóc đã xác nhận.

        const [sessions] = await connection.execute(
            `
            SELECT id
            FROM care_sessions
            WHERE id = ?
              AND booking_id = ?
              AND assignment_id = ?
              AND caregiver_id = ?
              AND customer_confirmation = 1
            FOR UPDATE
            `,
            [
                careRecord.id,
                booking_id,
                careRecord.assignment_id,
                caregiverId
            ]
        );

        if (sessions.length === 0) {
            throw createError(
                'Hồ sơ chăm sóc chưa được xác nhận.'
            );
        }

        // Mỗi booking chỉ có một đánh giá tồn tại.

        const [existing] = await connection.execute(
            `
            SELECT id
            FROM reviews
            WHERE booking_id = ?
            FOR UPDATE
            `,
            [booking_id]
        );

        if (existing.length > 0) {
            throw createError(
                'Booking này đã được đánh giá.',
                409
            );
        }

        const [result] = await connection.execute(
            `
            INSERT INTO reviews (
                booking_id,
                customer_id,
                caregiver_id,
                rating,
                comment
            )
            VALUES (?, ?, ?, ?, ?)
            `,
            [
                booking_id,
                user.userId,
                caregiverId,
                rating,
                comment?.trim() || null
            ]
        );

        const review = await getReviewById(
            result.insertId,
            user,
            connection
        );

        await connection.commit();

        return review;

    } catch (error) {
        await connection.rollback();
        throw error;

    } finally {
        connection.release();
    }
}


// 3. Lấy danh sách đánh giá theo vai trò

async function getReviews(user, filters = {}) {
    let sql = `${REVIEW_SELECT} WHERE 1 = 1`;

    const params = [];

    if (user.role === 'CUSTOMER') {
        sql += ' AND r.customer_id = ?';
        params.push(user.userId);
    }

    if (user.role === 'CAREGIVER') {
        sql += ' AND cp.user_id = ?';
        params.push(user.userId);
    }

    if (filters.booking_id) {
        sql += ' AND r.booking_id = ?';
        params.push(filters.booking_id);
    }

    if (filters.caregiver_id) {
        sql += ' AND r.caregiver_id = ?';
        params.push(filters.caregiver_id);
    }

    if (filters.rating) {
        sql += ' AND r.rating = ?';
        params.push(filters.rating);
    }

    sql += ' ORDER BY r.created_at DESC, r.id DESC';

    const [rows] = await pool.execute(sql, params);

    return rows;
}


// 4. CUSTOMER cập nhật đánh giá

async function updateReview(reviewId, data, user) {
    await getReviewById(reviewId, user);

    const fields = [];
    const params = [];

    if (data.rating !== undefined) {
        fields.push('rating = ?');
        params.push(data.rating);
    }

    if (data.comment !== undefined) {
        fields.push('comment = ?');
        params.push(data.comment?.trim() || null);
    }

    if (fields.length === 0) {
        throw createError(
            'Không có dữ liệu cần cập nhật.'
        );
    }

    params.push(reviewId, user.userId);

    await pool.execute(
        `
        UPDATE reviews
        SET ${fields.join(', ')}
        WHERE id = ?
          AND customer_id = ?
        `,
        params
    );

    return getReviewById(reviewId, user);
}


// 5. Xóa đánh giá

async function deleteReview(reviewId, user) {
    await getReviewById(reviewId, user);

    let sql = 'DELETE FROM reviews WHERE id = ?';

    const params = [reviewId];

    if (user.role === 'CUSTOMER') {
        sql += ' AND customer_id = ?';
        params.push(user.userId);
    }

    const [result] = await pool.execute(sql, params);

    if (result.affectedRows === 0) {
        throw createError(
            'Không tìm thấy đánh giá cần xóa.',
            404
        );
    }

    return {
        id: String(reviewId)
    };
}


// 6. Kiểm tra người chăm sóc tồn tại

async function ensureCaregiverExists(caregiverId) {
    const [rows] = await pool.execute(
        `
        SELECT id
        FROM caregiver_profiles
        WHERE id = ?
        `,
        [caregiverId]
    );

    if (rows.length === 0) {
        throw createError(
            'Không tìm thấy người chăm sóc.',
            404
        );
    }
}


// 7. Xem đánh giá công khai của người chăm sóc

async function getCaregiverReviews(caregiverId) {
    await ensureCaregiverExists(caregiverId);

    const [rows] = await pool.execute(
        `
        SELECT
            r.id,
            r.caregiver_id,
            r.rating,
            r.comment,
            r.created_at,
            r.updated_at

        FROM reviews r

        WHERE r.caregiver_id = ?

        ORDER BY r.created_at DESC, r.id DESC
        `,
        [caregiverId]
    );

    return rows;
}


// 8. Thống kê điểm đánh giá

async function getCaregiverSummary(caregiverId) {
    await ensureCaregiverExists(caregiverId);

    const [rows] = await pool.execute(
        `
        SELECT
            COUNT(*) AS total_reviews,

            COALESCE(
                ROUND(AVG(rating), 2),
                0
            ) AS average_rating,

            COALESCE(SUM(rating = 5), 0) AS five_stars,
            COALESCE(SUM(rating = 4), 0) AS four_stars,
            COALESCE(SUM(rating = 3), 0) AS three_stars,
            COALESCE(SUM(rating = 2), 0) AS two_stars,
            COALESCE(SUM(rating = 1), 0) AS one_star

        FROM reviews

        WHERE caregiver_id = ?
        `,
        [caregiverId]
    );

    const summary = rows[0];

    return {
        caregiver_id: String(caregiverId),

        total_reviews: Number(summary.total_reviews),

        average_rating: Number(summary.average_rating),

        rating_distribution: {
            5: Number(summary.five_stars),
            4: Number(summary.four_stars),
            3: Number(summary.three_stars),
            2: Number(summary.two_stars),
            1: Number(summary.one_star)
        }
    };
}

module.exports = {
    createReview,
    getReviews,
    getReviewById,
    updateReview,
    deleteReview,
    getCaregiverReviews,
    getCaregiverSummary
};