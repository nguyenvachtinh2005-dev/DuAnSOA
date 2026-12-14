function notFound(req, res) {
    res.status(404).json({
        success: false,
        message: 'Không tìm thấy API được yêu cầu.'
    });
}

function errorHandler(error, req, res, next) {
    if (error.code === 'ER_DUP_ENTRY') {
        return res.status(409).json({
            success: false,
            message: 'Booking này đã được đánh giá.'
        });
    }

    const status = error.statusCode || error.status || 500;

    if (status >= 500) {
        console.error(error.message);
    }

    res.status(status).json({
        success: false,
        message: status === 500
            ? 'Lỗi hệ thống Review Service.'
            : error.message
    });
}

module.exports = {
    notFound,
    errorHandler
};