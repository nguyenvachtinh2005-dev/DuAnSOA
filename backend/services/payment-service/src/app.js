require('dotenv').config();

const express = require('express');
const cors = require('cors');

const pool = require('./config/database');
const paymentRoutes = require('./routes/paymentRoutes');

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


// Kiểm tra service và database

app.get('/health', async (req, res) => {
    try {
        await pool.query('SELECT 1');

        res.status(200).json({
            success: true,
            service: 'Payment Service',
            status: 'UP',
            database: 'CONNECTED',
            port: Number(process.env.PORT || 3009)
        });

    } catch (error) {
        res.status(503).json({
            success: false,
            service: 'Payment Service',
            status: 'DOWN',
            database: 'DISCONNECTED'
        });
    }
});


// Payment API

app.use('/api/payments', paymentRoutes);


// Xử lý lỗi

app.use(notFound);
app.use(errorHandler);

module.exports = app;