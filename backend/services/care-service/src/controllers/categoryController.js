
const careService = require('../services/careService');

const categoryController = {
    // GET /api/care/categories
    async getAll(req, res, next) {
        try {
            const isAdmin = req.user?.role === 'ADMIN';
            const data = await careService.getCategories(isAdmin);

            res.status(200).json({
                success: true,
                message: 'Lấy danh sách danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // GET /api/care/categories/:id
    async getById(req, res, next) {
        try {
            const data = await careService.getCategoryById(req.params.id);

            if (!data.is_active && req.user?.role !== 'ADMIN') {
                return res.status(404).json({
                    success: false,
                    message: 'Không tìm thấy danh mục.'
                });
            }

            res.status(200).json({
                success: true,
                message: 'Lấy thông tin danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // POST /api/care/categories
    async create(req, res, next) {
        try {
            const data = await careService.createCategory(req.body);

            res.status(201).json({
                success: true,
                message: 'Thêm danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // PUT /api/care/categories/:id
    async update(req, res, next) {
        try {
            const data = await careService.updateCategory(
                req.params.id,
                req.body
            );

            res.status(200).json({
                success: true,
                message: 'Cập nhật danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // PATCH /api/care/categories/:id/status
    async updateStatus(req, res, next) {
        try {
            const data = await careService.updateCategoryStatus(
                req.params.id,
                req.body.is_active
            );

            res.status(200).json({
                success: true,
                message: 'Cập nhật trạng thái danh mục thành công.',
                data
            });
        } catch (error) {
            next(error);
        }
    },

    // DELETE /api/care/categories/:id
    async delete(req, res, next) {
        try {
            await careService.deleteCategory(req.params.id);

            res.status(200).json({
                success: true,
                message: 'Xóa danh mục thành công.'
            });
        } catch (error) {
            next(error);
        }
    }
};

module.exports = categoryController;
