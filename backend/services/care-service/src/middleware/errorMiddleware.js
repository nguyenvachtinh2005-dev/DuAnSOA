
const errorMiddleware = (err, req, res, next) => {
    console.error('Care Service Error:', err);

    if (err.code === 'ER_DUP_ENTRY') {
        return res.status(409).json({
            success: false,
            message: 'Tên danh mục đã tồn tại.'
        });
    }

    if (err.code === 'ER_ROW_IS_REFERENCED_2') {
        return res.status(409).json({
            success: false,
            message: 'Không thể xóa dữ liệu đang được sử dụng.'
        });
    }

    const statusCode = err.statusCode || 500;

    return res.status(statusCode).json({
        success: false,
        message: statusCode === 500
            ? 'Đã xảy ra lỗi từ máy chủ.'
            : err.message
    });
};

module.exports = errorMiddleware;
