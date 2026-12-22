const jwt = require('jsonwebtoken');

const PUBLIC_PREFIXES = [
    '/health',
    '/api/auth/login',
    '/api/auth/register',
    '/api/auth/refresh'
];

const PUBLIC_CARE_GET_PREFIXES = [
    '/api/care/categories',
    '/api/care/services'
];

const JWT_SECRET = process.env.JWT_SECRET || 'dev-secret-change-in-production';

function authMiddleware(req, res, next) {
    const path = req.originalUrl.split('?')[0];
    if (PUBLIC_PREFIXES.some((prefix) => path === prefix || path.startsWith(`${prefix}/`))) {
        return next();
    }

    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({
            success: false,
            message: 'Thiếu hoặc sai định dạng Bearer token.'
        });
    }

    const token = authHeader.slice(7).trim();
    try {
        const decoded = jwt.verify(token, JWT_SECRET);
        req.user = decoded;
        req.headers['x-user-id'] = String(decoded.userId ?? decoded.id ?? '');
        req.headers['x-user-role'] = String(decoded.role ?? '');
        return next();
    } catch (err) {
        return res.status(401).json({
            success: false,
            message: 'Token không hợp lệ hoặc đã hết hạn.'
        });
    }

    const isPublicCareGet =
        req.method === 'GET' &&
        PUBLIC_CARE_GET_PREFIXES.some(
            (prefix) => path === prefix || path.startsWith(`${prefix}/`)
        );

    if (isPublicCareGet && !req.headers.authorization) {
        return next();
    }
}

module.exports = authMiddleware;