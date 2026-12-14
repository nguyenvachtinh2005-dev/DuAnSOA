const notificationService = require(
    '../services/notificationService'
);


// 1. Tạo thông báo từ service nội bộ

async function createInternalNotification(req, res, next) {
    try {
        const data =
            await notificationService.createNotification(
                req.body
            );

        res.status(201).json({
            success: true,
            message: 'Tạo thông báo thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 2. ADMIN tạo thông báo hệ thống

async function createAdminNotification(req, res, next) {
    try {
        const data =
            await notificationService.createNotification({
                ...req.body,
                notification_type: 'SYSTEM'
            });

        res.status(201).json({
            success: true,
            message: 'Tạo thông báo hệ thống thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 3. Lấy danh sách thông báo

async function getNotifications(req, res, next) {
    try {
        const result =
            await notificationService.getNotifications(
                req.user.userId,
                req.query
            );

        res.status(200).json({
            success: true,
            message: 'Lấy danh sách thông báo thành công.',
            data: result.notifications,
            pagination: result.pagination
        });

    } catch (error) {
        next(error);
    }
}


// 4. Lấy chi tiết thông báo

async function getNotificationById(req, res, next) {
    try {
        const data =
            await notificationService.getNotificationById(
                req.params.id,
                req.user.userId
            );

        res.status(200).json({
            success: true,
            message: 'Lấy chi tiết thông báo thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 5. Đếm thông báo chưa đọc

async function getUnreadCount(req, res, next) {
    try {
        const data =
            await notificationService.getUnreadCount(
                req.user.userId
            );

        res.status(200).json({
            success: true,
            message: 'Lấy số thông báo chưa đọc thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 6. Đánh dấu thông báo đã đọc

async function markAsRead(req, res, next) {
    try {
        const data =
            await notificationService.markAsRead(
                req.params.id,
                req.user.userId
            );

        res.status(200).json({
            success: true,
            message: 'Đã đánh dấu thông báo là đã đọc.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 7. Đánh dấu tất cả thông báo đã đọc

async function markAllAsRead(req, res, next) {
    try {
        const data =
            await notificationService.markAllAsRead(
                req.user.userId
            );

        res.status(200).json({
            success: true,
            message: 'Đã đọc tất cả thông báo.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 8. Xóa thông báo

async function deleteNotification(req, res, next) {
    try {
        const data =
            await notificationService.deleteNotification(
                req.params.id,
                req.user.userId
            );

        res.status(200).json({
            success: true,
            message: 'Xóa thông báo thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}

module.exports = {
    createInternalNotification,
    createAdminNotification,
    getNotifications,
    getNotificationById,
    getUnreadCount,
    markAsRead,
    markAllAsRead,
    deleteNotification
};