const pool = require('../config/database');
const bookingClient = require('../clients/bookingClient');

function createError(message, statusCode = 400) {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
}

const PAYMENT_SELECT = `
    SELECT
        p.id,
        p.booking_id,
        p.customer_id,
        p.amount,
        p.payment_method,
        p.payment_status,
        p.transaction_reference,
        p.paid_at,
        p.refunded_at,
        p.created_at,
        p.updated_at,

        b.booking_status,
        b.scheduled_start,
        b.scheduled_end,

        up.full_name AS customer_name,
        uc.email AS customer_email,

        cs.name AS service_name

    FROM payments p

    LEFT JOIN bookings b
        ON p.booking_id = b.id

    LEFT JOIN user_profiles up
        ON p.customer_id = up.user_id

    LEFT JOIN user_credentials uc
        ON p.customer_id = uc.id

    LEFT JOIN care_services cs
        ON b.care_service_id = cs.id
`;


// 1. Lấy chi tiết thanh toán

async function getPaymentById(
    paymentId,
    user,
    db = pool
) {
    const [rows] = await db.execute(
        `${PAYMENT_SELECT} WHERE p.id = ?`,
        [paymentId]
    );

    if (rows.length === 0) {
        throw createError(
            'Không tìm thấy thông tin thanh toán.',
            404
        );
    }

    const payment = rows[0];

    if (
        user.role === 'CUSTOMER'
        && String(payment.customer_id) !== String(user.userId)
    ) {
        throw createError(
            'Bạn không có quyền xem thanh toán này.',
            403
        );
    }

    return payment;
}


// 2. Tạo yêu cầu thanh toán

async function createPayment(data, user, token) {
    const {
        booking_id,
        payment_method
    } = data;

    // Gọi REST API của Booking Service

    const booking = await bookingClient.getBookingById(
        booking_id,
        token
    );

    if (
        String(booking.customer_id) !== String(user.userId)
    ) {
        throw createError(
            'Booking không thuộc quyền sở hữu của bạn.',
            403
        );
    }

    const allowedStatuses = [
        'CONFIRMED',
        'IN_PROGRESS',
        'COMPLETED'
    ];

    if (!allowedStatuses.includes(booking.booking_status)) {
        throw createError(
            'Booking chưa đủ điều kiện thanh toán.'
        );
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        // Khóa booking để tránh tạo thanh toán trùng
        // và kiểm tra lại dữ liệu trước khi ghi.

        const [bookings] = await connection.execute(
            `
            SELECT
                id,
                customer_id,
                booking_status,
                total_amount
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
                'Bạn không có quyền thanh toán booking này.',
                403
            );
        }

        if (
            !allowedStatuses.includes(
                currentBooking.booking_status
            )
        ) {
            throw createError(
                'Trạng thái booking không cho phép thanh toán.'
            );
        }

        // Số tiền lấy từ booking, không lấy từ request.

        const amount = currentBooking.total_amount;

        if (
            !Number.isFinite(Number(amount))
            || Number(amount) <= 0
        ) {
            throw createError(
                'Số tiền thanh toán không hợp lệ.'
            );
        }

        const [existing] = await connection.execute(
            `
            SELECT id, payment_status
            FROM payments
            WHERE booking_id = ?
              AND payment_status IN ('PENDING', 'PAID')
            FOR UPDATE
            `,
            [booking_id]
        );

        if (existing.length > 0) {
            throw createError(
                'Booking đã có giao dịch đang chờ hoặc đã thanh toán.',
                409
            );
        }

        const [result] = await connection.execute(
            `
            INSERT INTO payments (
                booking_id,
                customer_id,
                amount,
                payment_method,
                payment_status
            )
            VALUES (?, ?, ?, ?, 'PENDING')
            `,
            [
                booking_id,
                user.userId,
                amount,
                payment_method
            ]
        );

        const payment = await getPaymentById(
            result.insertId,
            user,
            connection
        );

        await connection.commit();

        return payment;

    } catch (error) {
        await connection.rollback();
        throw error;

    } finally {
        connection.release();
    }
}


// 3. Lấy danh sách thanh toán

async function getPayments(user, filters = {}) {
    let sql = `${PAYMENT_SELECT} WHERE 1 = 1`;

    const params = [];

    if (user.role === 'CUSTOMER') {
        sql += ' AND p.customer_id = ?';
        params.push(user.userId);
    }

    if (filters.booking_id) {
        sql += ' AND p.booking_id = ?';
        params.push(filters.booking_id);
    }

    if (filters.payment_status) {
        sql += ' AND p.payment_status = ?';
        params.push(filters.payment_status);
    }

    sql += ' ORDER BY p.created_at DESC, p.id DESC';

    const [rows] = await pool.execute(sql, params);

    return rows;
}


// 4. ADMIN cập nhật trạng thái thanh toán

async function updatePaymentStatus(
    paymentId,
    data,
    user,
    token
) {
    const {
        payment_status,
        transaction_reference
    } = data;

    const payment = await getPaymentById(
        paymentId,
        user
    );

    if (payment.payment_status !== 'PENDING') {
        throw createError(
            'Chỉ có thể cập nhật thanh toán đang chờ.',
            409
        );
    }

    // Kiểm tra booking qua REST API trước khi xác nhận.

    if (payment_status === 'PAID') {
        const booking = await bookingClient.getBookingById(
            payment.booking_id,
            token
        );

        if (
            ![
                'CONFIRMED',
                'IN_PROGRESS',
                'COMPLETED'
            ].includes(booking.booking_status)
        ) {
            throw createError(
                'Booking không đủ điều kiện thanh toán.'
            );
        }
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        // Khóa booking trước để đồng nhất thứ tự khóa.

        const [bookings] = await connection.execute(
            `
            SELECT id, booking_status
            FROM bookings
            WHERE id = ?
            FOR UPDATE
            `,
            [payment.booking_id]
        );

        const [rows] = await connection.execute(
            `
            SELECT *
            FROM payments
            WHERE id = ?
            FOR UPDATE
            `,
            [paymentId]
        );

        if (rows.length === 0) {
            throw createError(
                'Không tìm thấy thanh toán.',
                404
            );
        }

        const current = rows[0];

        if (current.payment_status !== 'PENDING') {
            throw createError(
                'Thanh toán không còn ở trạng thái PENDING.',
                409
            );
        }

        if (payment_status === 'PAID') {
            if (
                bookings.length === 0
                || ![
                    'CONFIRMED',
                    'IN_PROGRESS',
                    'COMPLETED'
                ].includes(bookings[0].booking_status)
            ) {
                throw createError(
                    'Booking không đủ điều kiện thanh toán.'
                );
            }

            const reference =
                transaction_reference?.trim() || null;

            if (
                current.payment_method !== 'CASH'
                && !reference
            ) {
                throw createError(
                    'Vui lòng cung cấp mã giao dịch.'
                );
            }

            await connection.execute(
                `
                UPDATE payments
                SET payment_status = 'PAID',
                    transaction_reference = ?,
                    paid_at = NOW()
                WHERE id = ?
                `,
                [reference, paymentId]
            );

        } else if (payment_status === 'FAILED') {
            await connection.execute(
                `
                UPDATE payments
                SET payment_status = 'FAILED'
                WHERE id = ?
                `,
                [paymentId]
            );

        } else {
            throw createError(
                'Trạng thái thanh toán không hợp lệ.'
            );
        }

        const updatedPayment = await getPaymentById(
            paymentId,
            user,
            connection
        );

        await connection.commit();

        return updatedPayment;

    } catch (error) {
        await connection.rollback();
        throw error;

    } finally {
        connection.release();
    }
}


// 5. ADMIN xác nhận hoàn tiền

async function refundPayment(paymentId, user, token) {
    const payment = await getPaymentById(
        paymentId,
        user
    );

    if (payment.payment_status !== 'PAID') {
        throw createError(
            'Chỉ có thể hoàn tiền giao dịch đã thanh toán.',
            409
        );
    }

    const booking = await bookingClient.getBookingById(
        payment.booking_id,
        token
    );

    if (booking.booking_status !== 'CANCELLED') {
        throw createError(
            'Chỉ hỗ trợ hoàn tiền booking đã hủy.'
        );
    }

    const connection = await pool.getConnection();

    try {
        await connection.beginTransaction();

        const [bookings] = await connection.execute(
            `
            SELECT id, booking_status
            FROM bookings
            WHERE id = ?
            FOR UPDATE
            `,
            [payment.booking_id]
        );

        if (
            bookings.length === 0
            || bookings[0].booking_status !== 'CANCELLED'
        ) {
            throw createError(
                'Booking chưa đủ điều kiện hoàn tiền.'
            );
        }

        const [result] = await connection.execute(
            `
            UPDATE payments
            SET payment_status = 'REFUNDED',
                refunded_at = NOW()
            WHERE id = ?
              AND payment_status = 'PAID'
            `,
            [paymentId]
        );

        if (result.affectedRows === 0) {
            throw createError(
                'Giao dịch không còn đủ điều kiện hoàn tiền.',
                409
            );
        }

        const updatedPayment = await getPaymentById(
            paymentId,
            user,
            connection
        );

        await connection.commit();

        return updatedPayment;

    } catch (error) {
        await connection.rollback();
        throw error;

    } finally {
        connection.release();
    }
}

module.exports = {
    createPayment,
    getPayments,
    getPaymentById,
    updatePaymentStatus,
    refundPayment
};