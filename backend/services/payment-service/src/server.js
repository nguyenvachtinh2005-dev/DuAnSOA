require('dotenv').config();

const app = require('./app');
const pool = require('./config/database');

const PORT = Number(process.env.PORT || 3009);

async function startServer() {
    try {
        if (!process.env.JWT_SECRET) {
            throw new Error('Thiếu cấu hình JWT_SECRET.');
        }

        await pool.query('SELECT 1');

        console.log(
            'MySQL Payment Service kết nối thành công!'
        );

        app.listen(PORT, () => {
            console.log(
                `Payment Service đang chạy tại http://localhost:${PORT}`
            );
        });

    } catch (error) {
        console.error(
            'Không thể khởi động Payment Service:',
            error.message
        );

        process.exit(1);
    }
}

startServer();