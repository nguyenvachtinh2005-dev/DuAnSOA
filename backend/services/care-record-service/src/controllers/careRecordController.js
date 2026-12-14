const careRecordService = require('../services/careRecordService');

async function getRecords(req, res, next) {
    try {
        const data = await careRecordService.getRecords(
            req.user,
            req.query
        );

        res.status(200).json({
            success: true,
            message: 'Lấy danh sách hồ sơ chăm sóc thành công.',
            data
        });
    } catch (error) {
        next(error);
    }
}

async function getRecordById(req, res, next) {
    try {
        const data = await careRecordService.getRecordById(
            req.params.id,
            req.user
        );

        res.status(200).json({
            success: true,
            message: 'Lấy chi tiết hồ sơ chăm sóc thành công.',
            data
        });
    } catch (error) {
        next(error);
    }
}

async function createRecord(req, res, next) {
    try {
        const data = await careRecordService.createRecord(
            req.body,
            req.user,
            req.accessToken
        );

        res.status(201).json({
            success: true,
            message: 'Tạo hồ sơ chăm sóc thành công.',
            data
        });
    } catch (error) {
        next(error);
    }
}

async function updateRecord(req, res, next) {
    try {
        const data = await careRecordService.updateRecord(
            req.params.id,
            req.body,
            req.user,
            req.accessToken
        );

        res.status(200).json({
            success: true,
            message: 'Cập nhật hồ sơ chăm sóc thành công.',
            data
        });
    } catch (error) {
        next(error);
    }
}

async function confirmRecord(req, res, next) {
    try {
        const data = await careRecordService.confirmRecord(
            req.params.id,
            req.user,
            req.accessToken
        );

        res.status(200).json({
            success: true,
            message: 'Xác nhận hồ sơ chăm sóc thành công.',
            data
        });
    } catch (error) {
        next(error);
    }
}

module.exports = {
    getRecords,
    getRecordById,
    createRecord,
    updateRecord,
    confirmRecord
};