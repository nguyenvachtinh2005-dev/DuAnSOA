const pool = require('../config/database');

function createError(message, statusCode = 400) {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
}

const NOTIFICATION_SELECT = `
    SELECT
        id,
        user_id,
        notification_type,
        title,
        message,
        reference_type,
        reference_id,
        is_read,
        read_at,
        created_at
    FROM notifications
`;


// 1. Tạo thông báo

async function createNotification(data) {
    const {
        user_id,
        notification_type,
        title,
        message,
        reference_type,
        reference_id
    } = data;

    const [users] = await pool.execute(
        `
        SELECT id
        FROM user_credentials
        WHERE id = ?
        `,
        [user_id]
    );

    if (users.length === 0) {
        throw createError(
            'Không tìm thấy người nhận thông báo.',
            404
        );
    }

    const [result] = await pool.execute(
        `
        INSERT INTO notifications (
            user_id,
            notification_type,
            title,
            message,
            reference_type,
            reference_id,
            is_read
        )
        VALUES (?, ?, ?, ?, ?, ?, 0)
        `,
        [
            user_id,
            notification_type,
            title.trim(),
            message.trim(),
            reference_type?.trim() || null,
            reference_id ?? null
        ]
    );

    const [rows] = await pool.execute(
        `${NOTIFICATION_SELECT} WHERE id = ?`,
        [result.insertId]
    );

    return rows[0];
}


// 2. Lấy danh sách thông báo của người dùng

async function getNotifications(userId, filters = {}) {
    let where = ' WHERE user_id = ?';

    const params = [userId];

    if (filters.is_read !== undefined) {
        where += ' AND is_read = ?';
        params.push(Number(filters.is_read));
    }

    if (filters.notification_type) {
        where += ' AND notification_type = ?';
        params.push(filters.notification_type);
    }

    const page = Number(filters.page || 1);
    const limit = Number(filters.limit || 20);
    const offset = (page - 1) * limit;

    const [countRows] = await pool.execute(
        `
        SELECT COUNT(*) AS total
        FROM notifications
        ${where}
        `,
        params
    );

    const [rows] = await pool.execute(
        `
        ${NOTIFICATION_SELECT}
        ${where}
        ORDER BY created_at DESC, id DESC
        LIMIT ? OFFSET ?
        `,
        [...params, limit, offset]
    );

    const total = Number(countRows[0].total);

    return {
        notifications: rows,

        pagination: {
            page,
            limit,
            total,
            total_pages: Math.ceil(total / limit)
        }
    };
}


// 3. Lấy chi tiết thông báo

async function getNotificationById(
    notificationId,
    userId
) {
    const [rows] = await pool.execute(
        `
        ${NOTIFICATION_SELECT}
        WHERE id = ?
          AND user_id = ?
        `,
        [notificationId, userId]
    );

    if (rows.length === 0) {
        throw createError(
            'Không tìm thấy thông báo.',
            404
        );
    }

    return rows[0];
}


// 4. Đếm thông báo chưa đọc

async function getUnreadCount(userId) {
    const [rows] = await pool.execute(
        `
        SELECT COUNT(*) AS unread_count
        FROM notifications
        WHERE user_id = ?
          AND is_read = 0
        `,
        [userId]
    );

    return {
        unread_count: Number(rows[0].unread_count)
    };
}


// 5. Đánh dấu một thông báo đã đọc

async function markAsRead(notificationId, userId) {
    await getNotificationById(
        notificationId,
        userId
    );

    await pool.execute(
        `
        UPDATE notifications
        SET is_read = 1,
            read_at = NOW()
        WHERE id = ?
          AND user_id = ?
          AND is_read = 0
        `,
        [notificationId, userId]
    );

    return getNotificationById(
        notificationId,
        userId
    );
}


// 6. Đánh dấu tất cả thông báo đã đọc

async function markAllAsRead(userId) {
    const [result] = await pool.execute(
        `
        UPDATE notifications
        SET is_read = 1,
            read_at = NOW()
        WHERE user_id = ?
          AND is_read = 0
        `,
        [userId]
    );

    return {
        updated_count: result.affectedRows
    };
}


// 7. Xóa thông báo

async function deleteNotification(
    notificationId,
    userId
) {
    const [result] = await pool.execute(
        `
        DELETE FROM notifications
        WHERE id = ?
          AND user_id = ?
        `,
        [notificationId, userId]
    );

    if (result.affectedRows === 0) {
        throw createError(
            'Không tìm thấy thông báo cần xóa.',
            404
        );
    }

    return {
        id: String(notificationId)
    };
}

module.exports = {
    createNotification,
    getNotifications,
    getNotificationById,
    getUnreadCount,
    markAsRead,
    markAllAsRead,
    deleteNotification
};