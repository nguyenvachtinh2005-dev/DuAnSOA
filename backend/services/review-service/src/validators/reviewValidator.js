function invalid(res, message) {
    return res.status(400).json({
        success: false,
        message
    });
}

function isValidId(value) {
    if (!['string', 'number'].includes(typeof value)) {
        return false;
    }

    if (
        typeof value === 'number'
        && !Number.isSafeInteger(value)
    ) {
        return false;
    }

    const id = String(value);

    return /^[1-9]\d{0,19}$/.test(id)
        && BigInt(id) <= 18446744073709551615n;
}

function isValidRating(rating) {
    return Number.isInteger(rating)
        && rating >= 1
        && rating <= 5;
}

function isValidComment(comment) {
    return comment === undefined
        || comment === null
        || (
            typeof comment === 'string'
            && comment.length <= 2000
        );
}

function validateId(req, res, next) {
    if (!isValidId(req.params.id)) {
        return invalid(res, 'ID không hợp lệ.');
    }

    next();
}

function validateCreateReview(req, res, next) {
    const {
        booking_id,
        rating,
        comment
    } = req.body || {};

    if (!isValidId(booking_id)) {
        return invalid(res, 'Booking ID không hợp lệ.');
    }

    if (!isValidRating(rating)) {
        return invalid(
            res,
            'Điểm đánh giá phải là số nguyên từ 1 đến 5.'
        );
    }

    if (!isValidComment(comment)) {
        return invalid(
            res,
            'Nội dung đánh giá tối đa 2000 ký tự.'
        );
    }

    next();
}

function validateUpdateReview(req, res, next) {
    const {
        rating,
        comment
    } = req.body || {};

    if (rating === undefined && comment === undefined) {
        return invalid(
            res,
            'Vui lòng cung cấp nội dung cần cập nhật.'
        );
    }

    if (
        rating !== undefined
        && !isValidRating(rating)
    ) {
        return invalid(
            res,
            'Điểm đánh giá phải là số nguyên từ 1 đến 5.'
        );
    }

    if (!isValidComment(comment)) {
        return invalid(
            res,
            'Nội dung đánh giá tối đa 2000 ký tự.'
        );
    }

    next();
}

function validateListReviews(req, res, next) {
    const {
        booking_id,
        caregiver_id,
        rating
    } = req.query;

    if (
        booking_id !== undefined
        && !isValidId(booking_id)
    ) {
        return invalid(res, 'Booking ID không hợp lệ.');
    }

    if (
        caregiver_id !== undefined
        && !isValidId(caregiver_id)
    ) {
        return invalid(res, 'Caregiver ID không hợp lệ.');
    }

    if (
        rating !== undefined
        && !['1', '2', '3', '4', '5'].includes(rating)
    ) {
        return invalid(res, 'Điểm đánh giá không hợp lệ.');
    }

    next();
}

module.exports = {
    validateId,
    validateCreateReview,
    validateUpdateReview,
    validateListReviews
};