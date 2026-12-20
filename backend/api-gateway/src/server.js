require('dotenv').config();
const express = require('express');
const cors = require('cors');

const loggerMiddleware = require('./middlewares/loggerMiddleware');
const authMiddleware = require('./middlewares/authMiddleware');
const errorMiddleware = require('./middlewares/errorMiddleware');

const app = express();
const PORT = Number(process.env.PORT) || 3000;
const HOST = process.env.HOST || '0.0.0.0';

app.disable('x-powered-by');
app.use(express.json());
app.use(cors({ origin: process.env.CORS_ORIGIN || '*' }));
app.use(loggerMiddleware);

app.get('/health', (req, res) => {
    res.status(200).json({
        status: 'ok',
        gateway: 'api-gateway'
    });
});

app.use(authMiddleware);

// Các nhánh/chức năng cần liên kết tới service nào thì gắn route/proxy tương ứng tại đây.

app.use((req, res) => {
    res.status(404).json({
        success: false,
        message: 'Route không tồn tại trên API Gateway.'
    });
});

app.use(errorMiddleware);

app.listen(PORT, HOST, () => {
    console.log(`API Gateway đang chạy tại http://${HOST}:${PORT}`);
});