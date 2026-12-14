const express = require('express');

const reviewController = require(
    '../controllers/reviewController'
);

const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

const {
    validateId,
    validateCreateReview,
    validateUpdateReview,
    validateListReviews
} = require('../validators/reviewValidator');

const router = express.Router();


// API công khai

router.get(
    '/caregiver/:id/summary',
    validateId,
    reviewController.getCaregiverSummary
);

router.get(
    '/caregiver/:id',
    validateId,
    reviewController.getCaregiverReviews
);


// Các API bên dưới yêu cầu đăng nhập

router.use(authenticateToken);


// CUSTOMER tạo đánh giá

router.post(
    '/',
    authorizeRoles('CUSTOMER'),
    validateCreateReview,
    reviewController.createReview
);


// Xem danh sách đánh giá

router.get(
    '/',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    validateListReviews,
    reviewController.getReviews
);


// Xem chi tiết đánh giá

router.get(
    '/:id',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    validateId,
    reviewController.getReviewById
);


// CUSTOMER cập nhật đánh giá

router.patch(
    '/:id',
    authorizeRoles('CUSTOMER'),
    validateId,
    validateUpdateReview,
    reviewController.updateReview
);


// CUSTOMER hoặc ADMIN xóa đánh giá

router.delete(
    '/:id',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    validateId,
    reviewController.deleteReview
);

module.exports = router;