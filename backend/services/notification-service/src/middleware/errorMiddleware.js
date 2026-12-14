function notFound(req, res) {
    res.status(404).json({
        success: false,
        message: 'Không tìm thấy API được yêu cầu.'
    });
}

function errorHandler(error, req, res, next) {
    const status = error.statusCode
        || error.status
        || 500;

    if (status >= 500) {
        console.error(error.message);
    }

    res.status(status).json({
        success: false,
        message: status === 500
            ? 'Lỗi hệ thống Notification Service.'
            : error.message
    });
}

module.exports = {
    notFound,
    errorHandler
};