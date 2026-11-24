
require('dotenv').config();

const express = require('express');
const cors = require('cors');

const careRoutes = require('./routes/careRoutes');
const errorMiddleware = require('./middleware/errorMiddleware');

const app = express();

app.use(cors({
    origin: process.env.FRONTEND_URL || 'http://127.0.0.1:5500',
    methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
    allowedHeaders: ['Content-Type', 'Authorization']
}));

app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// Kiểm tra tình trạng service
app.get('/health', (req, res) => {
    res.status(200).json({
        success: true,
        message: 'Care Service đang hoạt động!',
        service: 'care-service',
        port: process.env.PORT || 3004
    });
});

// API quản lý dịch vụ chăm sóc
app.use('/api/care', careRoutes);

// API không tồn tại
app.use((req, res) => {
    res.status(404).json({
        success: false,
        message: 'Không tìm thấy API yêu cầu.'
    });
});

// Xử lý lỗi
app.use(errorMiddleware);

module.exports = app;
