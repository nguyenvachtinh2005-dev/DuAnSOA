const express = require('express');

const paymentController = require(
    '../controllers/paymentController'
);

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

const {
    validateId,
    validateCreatePayment,
    validateUpdateStatus,
    validateListPayments
} = require('../validators/paymentValidator');

const router = express.Router();

router.use(authenticateToken);


// CUSTOMER tạo thanh toán

router.post(
    '/',
    authorizeRoles('CUSTOMER'),
    validateCreatePayment,
    paymentController.createPayment
);


// CUSTOMER và ADMIN xem danh sách

router.get(
    '/',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    validateListPayments,
    paymentController.getPayments
);


// CUSTOMER và ADMIN xem chi tiết

router.get(
    '/:id',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    validateId,
    paymentController.getPaymentById
);


// ADMIN cập nhật trạng thái

router.patch(
    '/:id/status',
    authorizeRoles('ADMIN'),
    validateId,
    validateUpdateStatus,
    paymentController.updatePaymentStatus
);


// ADMIN xác nhận hoàn tiền

router.patch(
    '/:id/refund',
    authorizeRoles('ADMIN'),
    validateId,
    paymentController.refundPayment
);

module.exports = router;