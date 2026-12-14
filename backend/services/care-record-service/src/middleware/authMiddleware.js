const jwt = require('jsonwebtoken');
const { AppError } = require('./errorMiddleware');

function authenticateToken(req, res, next) {
    const authorization = req.headers.authorization;

    if (!authorization || !authorization.startsWith('Bearer ')) {
        return next(new AppError('Vui lòng đăng nhập.', 401));
    }

    try {
        const token = authorization.slice(7).trim();

        const decoded = jwt.verify(
            token,
            process.env.JWT_SECRET,
            { algorithms: ['HS256'] }
        );

        const userId = String(decoded.userId || '');
        const role = decoded.role;

        if (!/^[1-9]\d*$/.test(userId)) {
            throw new Error('Invalid user ID');
        }

        if (!['ADMIN', 'CUSTOMER', 'CAREGIVER'].includes(role)) {
            throw new Error('Invalid role');
        }

        req.user = {
            userId,
            email: decoded.email,
            role
        };

        req.accessToken = token;

        next();
    } catch (error) {
        next(new AppError(
            'Token không hợp lệ hoặc đã hết hạn.',
            401
        ));
    }
}

function authorizeRoles(...roles) {
    return (req, res, next) => {
        if (!req.user || !roles.includes(req.user.role)) {
            return next(new AppError(
                'Bạn không có quyền thực hiện chức năng này.',
                403
            ));
        }

        next();
    };
}

module.exports = {
    authenticateToken,
    authorizeRoles
};