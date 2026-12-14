const PAYMENT_METHODS = [
    'CASH',
    'BANK_TRANSFER',
    'E_WALLET'
];

function invalid(res, message) {
    return res.status(400).json({
        success: false,
        message
    });
}

function isValidId(value) {
    if (typeof value === 'number'
        && !Number.isSafeInteger(value)) {
        return false;
    }

    if (!['string', 'number'].includes(typeof value)) {
        return false;
    }

    const id = String(value);

    return /^[1-9]\d{0,19}$/.test(id)
        && BigInt(id) <= 18446744073709551615n;
}

function validateId(req, res, next) {
    if (!isValidId(req.params.id)) {
        return invalid(res, 'Payment ID không hợp lệ.');
    }

    next();
}

function validateCreatePayment(req, res, next) {
    const {
        booking_id,
        payment_method
    } = req.body || {};

    if (!isValidId(booking_id)) {
        return invalid(res, 'Booking ID không hợp lệ.');
    }

    if (!PAYMENT_METHODS.includes(payment_method)) {
        return invalid(
            res,
            'Phương thức thanh toán không hợp lệ.'
        );
    }

    next();
}

function validateUpdateStatus(req, res, next) {
    const {
        payment_status,
        transaction_reference
    } = req.body || {};

    if (!['PAID', 'FAILED'].includes(payment_status)) {
        return invalid(
            res,
            'Trạng thái phải là PAID hoặc FAILED.'
        );
    }

    if (
        transaction_reference !== undefined
        && transaction_reference !== null
        && (
            typeof transaction_reference !== 'string'
            || !transaction_reference.trim()
            || transaction_reference.trim().length > 150
        )
    ) {
        return invalid(
            res,
            'Mã giao dịch không hợp lệ.'
        );
    }

    next();
}

function validateListPayments(req, res, next) {
    const {
        booking_id,
        payment_status
    } = req.query;

    if (booking_id !== undefined && !isValidId(booking_id)) {
        return invalid(res, 'Booking ID không hợp lệ.');
    }

    if (
        payment_status !== undefined
        && ![
            'PENDING',
            'PAID',
            'FAILED',
            'REFUNDED'
        ].includes(payment_status)
    ) {
        return invalid(
            res,
            'Trạng thái thanh toán không hợp lệ.'
        );
    }

    next();
}

module.exports = {
    validateId,
    validateCreatePayment,
    validateUpdateStatus,
    validateListPayments
};