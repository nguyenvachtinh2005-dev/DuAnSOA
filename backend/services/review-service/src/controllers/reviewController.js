const reviewService = require('../services/reviewService');


// 1. Tạo đánh giá

async function createReview(req, res, next) {
    try {
        const data = await reviewService.createReview(
            req.body,
            req.user,
            req.accessToken
        );

        res.status(201).json({
            success: true,
            message: 'Tạo đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 2. Lấy danh sách đánh giá

async function getReviews(req, res, next) {
    try {
        const data = await reviewService.getReviews(
            req.user,
            req.query
        );

        res.status(200).json({
            success: true,
            message: 'Lấy danh sách đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 3. Lấy chi tiết đánh giá

async function getReviewById(req, res, next) {
    try {
        const data = await reviewService.getReviewById(
            req.params.id,
            req.user
        );

        res.status(200).json({
            success: true,
            message: 'Lấy chi tiết đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 4. Cập nhật đánh giá

async function updateReview(req, res, next) {
    try {
        const data = await reviewService.updateReview(
            req.params.id,
            req.body,
            req.user
        );

        res.status(200).json({
            success: true,
            message: 'Cập nhật đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 5. Xóa đánh giá

async function deleteReview(req, res, next) {
    try {
        const data = await reviewService.deleteReview(
            req.params.id,
            req.user
        );

        res.status(200).json({
            success: true,
            message: 'Xóa đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 6. Xem đánh giá của người chăm sóc

async function getCaregiverReviews(req, res, next) {
    try {
        const data =
            await reviewService.getCaregiverReviews(
                req.params.id
            );

        res.status(200).json({
            success: true,
            message: 'Lấy đánh giá người chăm sóc thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 7. Thống kê điểm đánh giá

async function getCaregiverSummary(req, res, next) {
    try {
        const data =
            await reviewService.getCaregiverSummary(
                req.params.id
            );

        res.status(200).json({
            success: true,
            message: 'Lấy thống kê đánh giá thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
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