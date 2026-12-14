const express = require('express');
const cors = require('cors');

const careRecordRoutes = require('./routes/careRecordRoutes');

const {
    errorMiddleware
} = require('./middleware/errorMiddleware');

const app = express();

app.use(cors({
    origin: process.env.FRONTEND_ORIGIN
        || 'http://localhost:5500'
}));

app.use(express.json());
app.use(express.urlencoded({ extended: true }));

app.get('/health', (req, res) => {
    res.status(200).json({
        success: true,
        message: 'Care Record Service đang hoạt động.',
        service: 'care-record-service',
        port: Number(process.env.PORT || 3008)
    });
});

app.use('/api/care-records', careRecordRoutes);

app.use((req, res) => {
    res.status(404).json({
        success: false,
        message: 'API không tồn tại.'
    });
});

app.use(errorMiddleware);

module.exports = app;