const express = require('express');
const jwt = require('jsonwebtoken');
const pool = require('./config/database');

const app = express();

function requireCaregiver(req, res, next) {
    const token = req.get('Authorization')?.match(/^Bearer (\S+)$/i)?.[1];
    if (!token) return res.status(401).json({ success: false, message: 'Yêu cầu đăng nhập.' });
    try {
        const user = jwt.verify(token, process.env.JWT_SECRET, { algorithms: ['HS256'] });
        if (user.role !== 'CAREGIVER') {
            return res.status(403).json({ success: false, message: 'Chỉ dành cho người chăm sóc.' });
        }
        if (!/^[1-9]\d*$/.test(String(user.userId))) {
            return res.status(401).json({ success: false, message: 'Phiên đăng nhập không hợp lệ.' });
        }
        req.caregiverUserId = user.userId;
        return next();
    } catch {
        return res.status(401).json({ success: false, message: 'Phiên đăng nhập không hợp lệ.' });
    }
}

app.get('/health', (_req, res) => res.json({ status: 'ok' }));
app.get('/api/notifications', requireCaregiver, async (req, res) => {
    const { limit = '30', before } = req.query;
    const count = Number(limit);
    if (typeof limit !== 'string' || !Number.isInteger(count) || count < 1 || count > 100 ||
        (before !== undefined && (typeof before !== 'string' || !/^[1-9]\d*$/.test(before)))) {
        return res.status(400).json({ success: false, message: 'Tham số phân trang không hợp lệ.' });
    }

    try {
        const params = [req.caregiverUserId];
        if (before !== undefined) params.push(before);
        params.push(count);
        const [data] = await pool.query(
            `SELECT id, notification_type, title, message, reference_type, reference_id, created_at
             FROM notifications
             WHERE user_id = ? AND notification_type IN ('ASSIGNMENT', 'BOOKING')
             ${before === undefined ? '' : 'AND id < ?'}
             ORDER BY id DESC LIMIT ?`,
            params
        );
        return res.json({ success: true, data });
    } catch {
        return res.status(500).json({ success: false, message: 'Không thể tải thông báo.' });
    }
});

module.exports = app;
