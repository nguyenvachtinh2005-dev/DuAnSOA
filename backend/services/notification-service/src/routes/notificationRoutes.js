const express = require('express');

const notificationController = require(
    '../controllers/notificationController'
);

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

const {
    authenticateInternalService
} = require('../middleware/internalAuthMiddleware');

const {
    validateId,
    validateCreateNotification,
    validateListNotifications
} = require('../validators/notificationValidator');

const router = express.Router();


// API dành riêng cho các service nội bộ

router.post(
    '/internal',
    authenticateInternalService,
    validateCreateNotification,
    notificationController.createInternalNotification
);


// Các API bên dưới yêu cầu JWT

router.use(authenticateToken);


// ADMIN tạo thông báo hệ thống

router.post(
    '/',
    authorizeRoles('ADMIN'),

    (req, res, next) => {
        req.body = {
            ...req.body,
            notification_type: 'SYSTEM'
        };

        next();
    },

    validateCreateNotification,
    notificationController.createAdminNotification
);


// Xem danh sách thông báo cá nhân

router.get(
    '/',
    validateListNotifications,
    notificationController.getNotifications
);


// Đếm thông báo chưa đọc

router.get(
    '/unread-count',
    notificationController.getUnreadCount
);


// Đánh dấu tất cả đã đọc

router.patch(
    '/read-all',
    notificationController.markAllAsRead
);


// Xem chi tiết thông báo

router.get(
    '/:id',
    validateId,
    notificationController.getNotificationById
);


// Đánh dấu một thông báo đã đọc

router.patch(
    '/:id/read',
    validateId,
    notificationController.markAsRead
);


// Xóa thông báo

router.delete(
    '/:id',
    validateId,
    notificationController.deleteNotification
);

module.exports = router;