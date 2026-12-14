const crypto = require('crypto');

function authenticateInternalService(req, res, next) {
    const providedKey = req.headers['x-internal-service-key'];
    const expectedKey = process.env.INTERNAL_SERVICE_KEY;

    if (!expectedKey) {
        return res.status(503).json({
            success: false,
            message: 'Chưa cấu hình xác thực service nội bộ.'
        });
    }

    if (typeof providedKey !== 'string') {
        return res.status(401).json({
            success: false,
            message: 'Thiếu khóa xác thực service nội bộ.'
        });
    }

    const providedBuffer = Buffer.from(providedKey);
    const expectedBuffer = Buffer.from(expectedKey);

    if (
        providedBuffer.length !== expectedBuffer.length
        || !crypto.timingSafeEqual(
            providedBuffer,
            expectedBuffer
        )
    ) {
        return res.status(403).json({
            success: false,
            message: 'Khóa xác thực service không hợp lệ.'
        });
    }

    next();
}

module.exports = {
    authenticateInternalService
};