
require('dotenv').config();

const app = require('./app');
const { testConnection } = require('./config/database');

const PORT = Number(process.env.PORT) || 3004;

const startServer = async () => {
    try {
        await testConnection();

        const server = app.listen(PORT, () => {
            console.log('====================================');
            console.log('CARE SERVICE STARTED SUCCESSFULLY');
            console.log(`Server: http://localhost:${PORT}`);
            console.log(`Health: http://localhost:${PORT}/health`);
            console.log(`API: http://localhost:${PORT}/api/care`);
            console.log('====================================');
        });

        server.on('error', (error) => {
            if (error.code === 'EADDRINUSE') {
                console.error(`Cổng ${PORT} đang được sử dụng.`);
            } else {
                console.error('Lỗi khởi động server:', error.message);
            }

            process.exit(1);
        });

    } catch (error) {
        console.error('Không thể khởi động Care Service:', error.message);
        process.exit(1);
    }
};

startServer();
