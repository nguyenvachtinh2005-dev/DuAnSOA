const accountService = require('../services/accountService');

function handleError(res, error) {
    console.error('Account Service Error:', error.message);

    return res.status(error.statusCode || 500).json({
        success: false,
        message: error.statusCode
            ? error.message
            : 'Đã xảy ra lỗi từ máy chủ.'
    });
}

function sendSuccess(res, message, data = null, statusCode = 200) {
    return res.status(statusCode).json({
        success: true,
        message,
        data
    });
}

function resolveTargetUserId(req) {
    if (req.user?.role === 'ADMIN') {
        return (
            req.params.userId ||
            req.params.customerId ||
            req.query.customerId ||
            req.query.userId ||
            req.user.userId
        );
    }

    return req.user.userId;
}

// ==================== PROFILE ====================

async function getUserNameById(req, res) {
    try {
        const requestedId = req.params.userId || req.params.id || req.query.userId;
        const targetId = req.user?.role === 'ADMIN'
            ? (requestedId || req.user.userId)
            : req.user.userId;

        if (
            req.user?.role !== 'ADMIN' &&
            requestedId &&
            Number(requestedId) !== Number(req.user.userId)
        ) {
            return res.status(403).json({
                success: false,
                message: 'Bạn không có quyền xem thông tin của tài khoản khác.'
            });
        }

        const fullName = await accountService.getUserNameById(targetId);

        return sendSuccess(res, 'Lấy tên người dùng thành công.', {
            user_id: Number(targetId),
            full_name: fullName
        });
    } catch (error) {
        return handleError(res, error);
    }
}

async function getProfile(req, res) {
    try {
        const result = await accountService.getProfile(resolveTargetUserId(req));

        return sendSuccess(res, 'Lấy thông tin cá nhân thành công.', result);
    } catch (error) {
        return handleError(res, error);
    }
}

async function createProfile(req, res) {
    try {
        const result = await accountService.createRegistrationProfile(req.body);
        return sendSuccess(res, 'Tạo hồ sơ cá nhân thành công.', result, 201);
    } catch (error) {
        return handleError(res, error);
    }
}

async function updateProfile(req, res) {
    try {
        const result = await accountService.updateProfile(
            resolveTargetUserId(req),
            req.body
        );

        return sendSuccess(
            res,
            'Cập nhật thông tin cá nhân thành công.',
            result
        );
    } catch (error) {
        return handleError(res, error);
    }
}

// ==================== RECIPIENTS ====================

async function getRecipients(req, res) {
    try {
        const result = await accountService.getRecipients(resolveTargetUserId(req));

        return sendSuccess(
            res,
            'Lấy danh sách người cần chăm sóc thành công.',
            result
        );
    } catch (error) {
        return handleError(res, error);
    }
}

async function getRecipientById(req, res) {
    try {
        const result = await accountService.getRecipientById(
            resolveTargetUserId(req),
            req.params.recipientId || req.params.id
        );

        return sendSuccess(res, 'Lấy thông tin thành công.', result);
    } catch (error) {
        return handleError(res, error);
    }
}

async function createRecipient(req, res) {
    try {
        const result = await accountService.createRecipient(
            resolveTargetUserId(req),
            req.body
        );

        return sendSuccess(
            res,
            'Thêm người cần chăm sóc thành công.',
            result,
            201
        );
    } catch (error) {
        return handleError(res, error);
    }
}

async function updateRecipient(req, res) {
    try {
        const result = await accountService.updateRecipient(
            resolveTargetUserId(req),
            req.params.recipientId || req.params.id,
            req.body
        );

        return sendSuccess(
            res,
            'Cập nhật người cần chăm sóc thành công.',
            result
        );
    } catch (error) {
        return handleError(res, error);
    }
}

async function deleteRecipient(req, res) {
    try {
        await accountService.deleteRecipient(
            resolveTargetUserId(req),
            req.params.recipientId || req.params.id
        );

        return sendSuccess(
            res,
            'Xóa người cần chăm sóc thành công.'
        );
    } catch (error) {
        return handleError(res, error);
    }
}

// ==================== ADDRESSES ====================

async function getAddresses(req, res) {
    try {
        const targetRole = req.query.role || req.user.role;
        const result = await accountService.getAddresses(
            resolveTargetUserId(req),
            targetRole,
            req.query.recipient_id || null
        );

        return sendSuccess(res, 'Lấy danh sách địa chỉ thành công.', result);
    } catch (error) {
        return handleError(res, error);
    }
}

async function createAddress(req, res) {
    try {
        const targetRole = req.body.role || req.query.role || req.user.role;
        const result = await accountService.createAddress(
            resolveTargetUserId(req),
            targetRole,
            req.body
        );

        return sendSuccess(
            res,
            'Thêm địa chỉ thành công.',
            result,
            201
        );
    } catch (error) {
        return handleError(res, error);
    }
}

async function updateAddress(req, res) {
    try {
        const targetRole = req.body.role || req.query.role || req.user.role;
        const result = await accountService.updateAddress(
            resolveTargetUserId(req),
            targetRole,
            req.params.addressId || req.params.id,
            req.body
        );

        return sendSuccess(res, 'Cập nhật địa chỉ thành công.', result);
    } catch (error) {
        return handleError(res, error);
    }
}

async function deleteAddress(req, res) {
    try {
        await accountService.deleteAddress(
            resolveTargetUserId(req),
            req.params.addressId || req.params.id
        );

        return sendSuccess(res, 'Xóa địa chỉ thành công.');
    } catch (error) {
        return handleError(res, error);
    }
}

module.exports = {
    getUserNameById,
    getProfile,
    createProfile,
    updateProfile,
    getRecipients,
    getRecipientById,
    createRecipient,
    updateRecipient,
    deleteRecipient,
    getAddresses,
    createAddress,
    updateAddress,
    deleteAddress
};