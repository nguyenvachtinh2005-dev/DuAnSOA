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
            message: 'Dữ liệu thanh toán đã tồn tại.'
        });
    }

    const status = error.statusCode || error.status || 500;

    if (status >= 500) {
        console.error(error);
    }

    res.status(status).json({
        success: false,
        message: status === 500
            ? 'Lỗi hệ thống Payment Service.'
            : error.message
    });
}

module.exports = {
    notFound,
    errorHandler
};