require('dotenv').config();

const express = require('express');
const cors = require('cors');

const pool = require('./config/database');

const notificationRoutes = require(
    './routes/notificationRoutes'
);

const {
    notFound,
    errorHandler
} = require('./middleware/errorMiddleware');

const app = express();

app.use(cors({
    origin: process.env.FRONTEND_ORIGIN
        || 'http://localhost:5500',

    credentials: true
}));

app.use(express.json());
app.use(express.urlencoded({ extended: true }));


// Kiểm tra trạng thái service

app.get('/health', async (req, res) => {
    try {
        await pool.query('SELECT 1');

        res.status(200).json({
            success: true,
            service: 'Notification Service',
            status: 'UP',
            database: 'CONNECTED',
            port: Number(process.env.PORT || 3011)
        });

    } catch (error) {
        res.status(503).json({
            success: false,
            service: 'Notification Service',
            status: 'DOWN',
            database: 'DISCONNECTED'
        });
    }
});


// Notification API

app.use('/api/notifications', notificationRoutes);


// Xử lý lỗi

app.use(notFound);
app.use(errorHandler);

module.exports = app;