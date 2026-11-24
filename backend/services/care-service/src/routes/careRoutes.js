
const express = require('express');

const router = express.Router();

const categoryController = require('../controllers/categoryController');
const careController = require('../controllers/careController');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

// Middleware xác định người dùng đã đăng nhập (nếu có).
// Các API GET vẫn cho phép truy cập công khai.
const optionalAuthentication = (req, res, next) => {
    const authHeader = req.headers.authorization;

    if (!authHeader) {
        return next();
    }

    return authenticateToken(req, res, next);
};

// =============================
// CATEGORY ROUTES
// =============================

// Lấy danh sách danh mục
router.get(
    '/categories',
    optionalAuthentication,
    categoryController.getAll
);

// Lấy chi tiết danh mục
router.get(
    '/categories/:id',
    optionalAuthentication,
    categoryController.getById
);

// Thêm danh mục - ADMIN
router.post(
    '/categories',
    authenticateToken,
    authorizeRoles('ADMIN'),
    categoryController.create
);

// Cập nhật danh mục - ADMIN
router.put(
    '/categories/:id',
    authenticateToken,
    authorizeRoles('ADMIN'),
    categoryController.update
);

// Bật/tắt danh mục - ADMIN
router.patch(
    '/categories/:id/status',
    authenticateToken,
    authorizeRoles('ADMIN'),
    categoryController.updateStatus
);

// Xóa danh mục - ADMIN
router.delete(
    '/categories/:id',
    authenticateToken,
    authorizeRoles('ADMIN'),
    categoryController.delete
);

// =============================
// CARE SERVICE ROUTES
// =============================

// Lấy danh sách dịch vụ
router.get(
    '/services',
    optionalAuthentication,
    careController.getAll
);

// Lấy dịch vụ theo ID
router.get(
    '/services/:id',
    optionalAuthentication,
    careController.getById
);

// Lấy dịch vụ theo danh mục
router.get(
    '/categories/:categoryId/services',
    optionalAuthentication,
    careController.getByCategory
);

// Thêm dịch vụ - ADMIN
router.post(
    '/services',
    authenticateToken,
    authorizeRoles('ADMIN'),
    careController.create
);

// Cập nhật dịch vụ - ADMIN
router.put(
    '/services/:id',
    authenticateToken,
    authorizeRoles('ADMIN'),
    careController.update
);

// Bật/tắt dịch vụ - ADMIN
router.patch(
    '/services/:id/status',
    authenticateToken,
    authorizeRoles('ADMIN'),
    careController.updateStatus
);

// Xóa dịch vụ - ADMIN
router.delete(
    '/services/:id',
    authenticateToken,
    authorizeRoles('ADMIN'),
    careController.delete
);

module.exports = router;
