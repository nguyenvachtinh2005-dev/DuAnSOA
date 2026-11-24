
const careService = require('../services/careService');

const careController = {
    // GET /api/care/services
    async getAll(req, res, next) {
        try {
            const isAdmin = req.user?.role === 'ADMIN';
            const data = await careService.getCareServices(isAdmin);

            res.status(200).json({
                success: true,
                message: 'Lấy danh sách dịch vụ thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // GET /api/care/services/:id
    async getById(req, res, next) {
        try {
            const data = await careService.getCareServiceById(req.params.id);

            if (
                req.user?.role !== 'ADMIN' &&
                data.service_status !== 'ACTIVE'
            ) {
                return res.status(404).json({
                    success: false,
                    message: 'Không tìm thấy dịch vụ.'
                });
            }

            res.status(200).json({
                success: true,
                message: 'Lấy thông tin dịch vụ thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // GET /api/care/categories/:categoryId/services
    async getByCategory(req, res, next) {
        try {
            const isAdmin = req.user?.role === 'ADMIN';

            const data = await careService.getServicesByCategory(
                req.params.categoryId,
                isAdmin
            );

            res.status(200).json({
                success: true,
                message: 'Lấy danh sách dịch vụ theo danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // POST /api/care/services
    async create(req, res, next) {
        try {
            const data = await careService.createCareService(req.body);

            res.status(201).json({
                success: true,
                message: 'Thêm dịch vụ thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // PUT /api/care/services/:id
    async update(req, res, next) {
        try {
            const data = await careService.updateCareService(
                req.params.id,
                req.body
            );

            res.status(200).json({
                success: true,
                message: 'Cập nhật dịch vụ thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // PATCH /api/care/services/:id/status
    async updateStatus(req, res, next) {
        try {
            const data = await careService.updateCareServiceStatus(
                req.params.id,
                req.body.service_status
            );

            res.status(200).json({
                success: true,
                message: 'Cập nhật trạng thái dịch vụ thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // DELETE /api/care/services/:id
    async delete(req, res, next) {
        try {
            await careService.deleteCareService(req.params.id);

            res.status(200).json({
                success: true,
                message: 'Xóa dịch vụ thành công.'
            });
        } catch (error) {
            next(error);
        }
    }
};

module.exports = careController;
