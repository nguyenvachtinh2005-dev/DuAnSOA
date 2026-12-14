require('dotenv').config();

const express = require('express');
const cors = require('cors');

const pool = require('./config/database');
const reviewRoutes = require('./routes/reviewRoutes');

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
            service: 'Review Service',
            status: 'UP',
            database: 'CONNECTED',
            port: Number(process.env.PORT || 3010)
        });

    } catch (error) {
        res.status(503).json({
            success: false,
            service: 'Review Service',
            status: 'DOWN',
            database: 'DISCONNECTED'
        });
    }
});


// Review API

app.use('/api/reviews', reviewRoutes);


// Xử lý lỗi

app.use(notFound);
app.use(errorHandler);

module.exports = app;