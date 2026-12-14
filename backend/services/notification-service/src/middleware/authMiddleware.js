const jwt = require('jsonwebtoken');

function authenticateToken(req, res, next) {
    const authorization = req.headers.authorization;

    if (
        !authorization
        || !authorization.startsWith('Bearer ')
    ) {
        return res.status(401).json({
            success: false,
            message: 'Vui lòng đăng nhập.'
        });
    }

    const token = authorization.substring(7).trim();

    try {
        const decoded = jwt.verify(
            token,
            process.env.JWT_SECRET,
            { algorithms: ['HS256'] }
        );

        if (
            !decoded.userId
            || !['CUSTOMER', 'CAREGIVER', 'ADMIN']
                .includes(decoded.role)
        ) {
            throw new Error('Invalid token');
        }

        req.user = {
            userId: String(decoded.userId),
            email: decoded.email,
            role: decoded.role
        };

        req.accessToken = token;

        next();

    } catch (error) {
        return res.status(401).json({
            success: false,
            message: 'Token không hợp lệ hoặc đã hết hạn.'
        });
    }
}

function authorizeRoles(...roles) {
    return (req, res, next) => {
        if (
            !req.user
            || !roles.includes(req.user.role)
        ) {
            return res.status(403).json({
                success: false,
                message: 'Bạn không có quyền thực hiện chức năng này.'
            });
        }

        next();
    };
}

module.exports = {
    authenticateToken,
    authorizeRoles
};