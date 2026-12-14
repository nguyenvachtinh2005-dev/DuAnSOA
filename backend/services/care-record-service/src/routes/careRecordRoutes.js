const express = require('express');

const router = express.Router();

const controller = require('../controllers/careRecordController');

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

const {
    validateIdParam,
    validateCreateRecord,
    validateUpdateRecord
} = require('../validators/careRecordValidator');

router.use(authenticateToken);

// Xem danh sách hồ sơ
router.get(
    '/',
    authorizeRoles('ADMIN', 'CAREGIVER', 'CUSTOMER'),
    controller.getRecords
);

// Xem chi tiết hồ sơ
router.get(
    '/:id',
    authorizeRoles('ADMIN', 'CAREGIVER', 'CUSTOMER'),
    validateIdParam,
    controller.getRecordById
);

// Tạo hồ sơ chăm sóc
router.post(
    '/',
    authorizeRoles('CAREGIVER'),
    validateCreateRecord,
    controller.createRecord
);

// Cập nhật hồ sơ chăm sóc
router.patch(
    '/:id',
    authorizeRoles('CAREGIVER'),
    validateIdParam,
    validateUpdateRecord,
    controller.updateRecord
);

// Khách hàng xác nhận hồ sơ
router.patch(
    '/:id/confirm',
    authorizeRoles('CUSTOMER'),
    validateIdParam,
    controller.confirmRecord
);

module.exports = router;