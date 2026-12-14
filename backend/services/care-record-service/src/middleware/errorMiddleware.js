class AppError extends Error {
    constructor(message, statusCode = 400) {
        super(message);
        this.statusCode = statusCode;
    }
}

function errorMiddleware(err, req, res, next) {
    const statusCode = err.statusCode || 500;

    if (statusCode >= 500) {
        console.error('Care Record Service:', err.message);
    }

    res.status(statusCode).json({
        success: false,
        message: statusCode === 500
            ? 'Đã xảy ra lỗi máy chủ.'
            : err.message
    });
}

module.exports = {
    AppError,
    errorMiddleware
};