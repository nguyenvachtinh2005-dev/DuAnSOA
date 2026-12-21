const authService = require('../services/authService');
const {
    validateRegister,
    validateLogin
} = require('../validators/authValidator');

function ensureAdmin(req, res) {
    if (!req.user || req.user.role !== 'ADMIN') {
        res.status(403).json({
            success: false,
            message: 'Bạn không có quyền truy cập chức năng quản trị.'
        });
        return false;
    }
    return true;
}

async function register(req, res) {
    try {
        const validationError = validateRegister(req.body);

        if (validationError) {
            return res.status(400).json({
                success: false,
                message: validationError
            });
        }

        const result = await authService.register(req.body);

        return res.status(201).json({
            success: true,
            message: 'Đăng ký tài khoản thành công.',
            data: result
        });
    } catch (error) {
        const statusCode = error.message === 'Email đã được sử dụng.' ? 409 : 500;

        return res.status(statusCode).json({
            success: false,
            message: statusCode === 500
                ? 'Lỗi máy chủ khi đăng ký tài khoản.'
                : error.message
        });
    }
}

async function login(req, res) {
    try {
        const validationError = validateLogin(req.body);

        if (validationError) {
            return res.status(400).json({
                success: false,
                message: validationError
            });
        }

        const result = await authService.login(req.body);

        return res.status(200).json({
            success: true,
            message: 'Đăng nhập thành công.',
            data: result
        });
    } catch (error) {
        const messages = [
            'Email hoặc mật khẩu không chính xác.',
            'Tài khoản đã bị khóa.',
            'Tài khoản đang chờ được phê duyệt.'
        ];

        const statusCode = messages.includes(error.message) ? 401 : 500;

        return res.status(statusCode).json({
            success: false,
            message: statusCode === 500
                ? 'Lỗi máy chủ khi đăng nhập.'
                : error.message
        });
    }
}

async function getMe(req, res) {
    try {
        const user = await authService.getCurrentUser(req.user.userId);

        return res.status(200).json({
            success: true,
            data: user
        });
    } catch (error) {
        return res.status(404).json({
            success: false,
            message: error.message
        });
    }
}

async function getAdminAccounts(req, res) {
    try {
        if (!ensureAdmin(req, res)) return;

        const { role, status } = req.query;
        const accounts = await authService.getAccountsByRole({ role, status });

        return res.status(200).json({
            success: true,
            data: accounts
        });
    } catch (error) {
        const isBadRequest =
            error.message === 'Vai trò tài khoản không hợp lệ.' ||
            error.message === 'Trạng thái tài khoản không hợp lệ.';

        return res.status(isBadRequest ? 400 : 500).json({
            success: false,
            message: isBadRequest ? error.message : 'Lỗi máy chủ khi lấy danh sách tài khoản.'
        });
    }
}

async function updateAdminAccountStatus(req, res) {
    try {
        if (!ensureAdmin(req, res)) return;

        const accountId = Number(req.params.id);
        const { account_status: accountStatus } = req.body;

        if (!Number.isInteger(accountId) || accountId <= 0) {
            return res.status(400).json({
                success: false,
                message: 'ID tài khoản không hợp lệ.'
            });
        }

        const updated = await authService.updateAccountStatus(accountId, accountStatus);

        return res.status(200).json({
            success: true,
            message: 'Cập nhật trạng thái tài khoản thành công.',
            data: updated
        });
    } catch (error) {
        if (error.message === 'Không tìm thấy tài khoản.') {
            return res.status(404).json({ success: false, message: error.message });
        }
        if (error.message === 'Trạng thái tài khoản không hợp lệ.') {
            return res.status(400).json({ success: false, message: error.message });
        }
        return res.status(500).json({
            success: false,
            message: 'Lỗi máy chủ khi cập nhật trạng thái tài khoản.'
        });
    }
}

async function deleteAdminAccount(req, res) {
    try {
        if (!ensureAdmin(req, res)) return;

        const accountId = Number(req.params.id);
        if (!Number.isInteger(accountId) || accountId <= 0) {
            return res.status(400).json({
                success: false,
                message: 'ID tài khoản không hợp lệ.'
            });
        }

        await authService.deleteAccount(accountId);

        return res.status(200).json({
            success: true,
            message: 'Xoá tài khoản thành công.'
        });
    } catch (error) {
        if (error.message === 'Không tìm thấy tài khoản.') {
            return res.status(404).json({ success: false, message: error.message });
        }
        return res.status(500).json({
            success: false,
            message: 'Lỗi máy chủ khi xoá tài khoản.'
        });
    }
}

module.exports = {
    register,
    login,
    getMe,
    getAdminAccounts,
    updateAdminAccountStatus,
    deleteAdminAccount
};