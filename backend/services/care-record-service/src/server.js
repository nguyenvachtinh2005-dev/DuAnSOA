require('dotenv').config();

const app = require('./app');
const pool = require('./config/database');

const PORT = Number(process.env.PORT || 3008);

async function startServer() {
    try {
        if (!process.env.JWT_SECRET) {
            throw new Error('JWT_SECRET chưa được cấu hình.');
        }

        await pool.query('SELECT 1');

        console.log(
            'MySQL Care Record Service kết nối thành công!'
        );

        app.listen(PORT, () => {
            console.log(
                `Care Record Service đang chạy tại cổng ${PORT}`
            );

            console.log(
                `Health: http://localhost:${PORT}/health`
            );
        });

    } catch (error) {
        console.error(
            'Không thể khởi động Care Record Service:',
            error.message
        );

        process.exit(1);
    }
}

startServer();