function errorMiddleware(err, req, res, next) {
    const requestId = req.headers['x-request-id'] || '-';
    console.error(`[Gateway Error][${requestId}]:`, err.message || err);

    if (res.headersSent) {
        return next(err);
    }

    const statusCode = Number.isInteger(err.status) ? err.status : 500;
    return res.status(statusCode).json({
        success: false,
        message: err.message || 'Lỗi máy chủ tại API Gateway.',
        requestId
    });
}

module.exports = errorMiddleware;