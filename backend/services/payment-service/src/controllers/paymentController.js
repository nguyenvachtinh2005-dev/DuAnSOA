const paymentService = require('../services/paymentService');


// 1. Tạo thanh toán

async function createPayment(req, res, next) {
    try {
        const data = await paymentService.createPayment(
            req.body,
            req.user,
            req.accessToken
        );

        res.status(201).json({
            success: true,
            message: 'Tạo yêu cầu thanh toán thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 2. Lấy danh sách thanh toán

async function getPayments(req, res, next) {
    try {
        const data = await paymentService.getPayments(
            req.user,
            req.query
        );

        res.status(200).json({
            success: true,
            message: 'Lấy danh sách thanh toán thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 3. Lấy chi tiết thanh toán

async function getPaymentById(req, res, next) {
    try {
        const data = await paymentService.getPaymentById(
            req.params.id,
            req.user
        );

        res.status(200).json({
            success: true,
            message: 'Lấy chi tiết thanh toán thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 4. Cập nhật trạng thái thanh toán

async function updatePaymentStatus(req, res, next) {
    try {
        const data = await paymentService.updatePaymentStatus(
            req.params.id,
            req.body,
            req.user,
            req.accessToken
        );

        res.status(200).json({
            success: true,
            message: 'Cập nhật trạng thái thanh toán thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}


// 5. Xác nhận hoàn tiền

async function refundPayment(req, res, next) {
    try {
        const data = await paymentService.refundPayment(
            req.params.id,
            req.user,
            req.accessToken
        );

        res.status(200).json({
            success: true,
            message: 'Ghi nhận hoàn tiền thành công.',
            data
        });

    } catch (error) {
        next(error);
    }
}

module.exports = {
    createPayment,
    getPayments,
    getPaymentById,
    updatePaymentStatus,
    refundPayment
};