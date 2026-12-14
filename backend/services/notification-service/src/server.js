require('dotenv').config();

const app = require('./app');
const pool = require('./config/database');

const PORT = Number(process.env.PORT || 3011);

async function startServer() {
    try {
        if (!process.env.JWT_SECRET) {
            throw new Error(
                'Thiếu cấu hình JWT_SECRET.'
            );
        }

        if (
            !process.env.INTERNAL_SERVICE_KEY
            || process.env.INTERNAL_SERVICE_KEY.length < 32
            || process.env.INTERNAL_SERVICE_KEY
                === 'your_internal_service_key'
        ) {
            throw new Error(
                'INTERNAL_SERVICE_KEY chưa được cấu hình an toàn.'
            );
        }

        await pool.query('SELECT 1');

        console.log(
            'MySQL Notification Service kết nối thành công!'
        );

        app.listen(PORT, () => {
            console.log(
                `Notification Service đang chạy tại http://localhost:${PORT}`
            );
        });

    } catch (error) {
        console.error(
            'Không thể khởi động Notification Service:',
            error.message
        );

        process.exit(1);
    }
}

startServer();