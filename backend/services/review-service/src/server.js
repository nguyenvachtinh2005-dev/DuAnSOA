require('dotenv').config();

const app = require('./app');
const pool = require('./config/database');

const PORT = Number(process.env.PORT || 3010);

async function startServer() {
    try {
        if (!process.env.JWT_SECRET) {
            throw new Error('Thiếu cấu hình JWT_SECRET.');
        }

        await pool.query('SELECT 1');

        console.log(
            'MySQL Review Service kết nối thành công!'
        );

        app.listen(PORT, () => {
            console.log(
                `Review Service đang chạy tại http://localhost:${PORT}`
            );
        });

    } catch (error) {
        console.error(
            'Không thể khởi động Review Service:',
            error.message
        );

        process.exit(1);
    }
}

startServer();