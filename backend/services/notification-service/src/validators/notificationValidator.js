const NOTIFICATION_TYPES = [
    'BOOKING',
    'ASSIGNMENT',
    'PAYMENT',
    'SYSTEM',
    'REVIEW'
];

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

function validateId(req, res, next) {
    if (!isValidId(req.params.id)) {
        return invalid(
            res,
            'Notification ID không hợp lệ.'
        );
    }

    next();
}

function validateCreateNotification(req, res, next) {
    const {
        user_id,
        notification_type,
        title,
        message,
        reference_type,
        reference_id
    } = req.body || {};

    if (!isValidId(user_id)) {
        return invalid(res, 'User ID không hợp lệ.');
    }

    if (!NOTIFICATION_TYPES.includes(notification_type)) {
        return invalid(
            res,
            'Loại thông báo không hợp lệ.'
        );
    }

    if (
        typeof title !== 'string'
        || !title.trim()
        || title.trim().length > 200
    ) {
        return invalid(
            res,
            'Tiêu đề phải có từ 1 đến 200 ký tự.'
        );
    }

    if (
        typeof message !== 'string'
        || !message.trim()
        || message.trim().length > 5000
    ) {
        return invalid(
            res,
            'Nội dung phải có từ 1 đến 5000 ký tự.'
        );
    }

    if (
        reference_type !== undefined
        && reference_type !== null
        && (
            typeof reference_type !== 'string'
            || !reference_type.trim()
            || reference_type.trim().length > 50
        )
    ) {
        return invalid(
            res,
            'Loại tham chiếu không hợp lệ.'
        );
    }

    if (
        reference_id !== undefined
        && reference_id !== null
        && !isValidId(reference_id)
    ) {
        return invalid(
            res,
            'ID tham chiếu không hợp lệ.'
        );
    }

    next();
}

function validateListNotifications(req, res, next) {
    const {
        is_read,
        notification_type,
        page,
        limit
    } = req.query;

    if (
        is_read !== undefined
        && !['0', '1'].includes(is_read)
    ) {
        return invalid(
            res,
            'is_read phải là 0 hoặc 1.'
        );
    }

    if (
        notification_type !== undefined
        && !NOTIFICATION_TYPES.includes(notification_type)
    ) {
        return invalid(
            res,
            'Loại thông báo không hợp lệ.'
        );
    }

    if (
        page !== undefined
        && (
            typeof page !== 'string'
            || !/^[1-9]\d*$/.test(page)
            || Number(page) > 1000000
        )
    ) {
        return invalid(res, 'Số trang không hợp lệ.');
    }

    if (
        limit !== undefined
        && (
            typeof limit !== 'string'
            || !/^[1-9]\d*$/.test(limit)
            || Number(limit) > 100
        )
    ) {
        return invalid(
            res,
            'Số lượng mỗi trang phải từ 1 đến 100.'
        );
    }

    next();
}

module.exports = {
    validateId,
    validateCreateNotification,
    validateListNotifications
};