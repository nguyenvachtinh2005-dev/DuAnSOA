
const mysql = require('mysql2/promise');
require('dotenv').config();

const pool = mysql.createPool({
    host: process.env.DB_HOST,
    port: Number(process.env.DB_PORT) || 3306,
    user: process.env.DB_USER,
    password: process.env.DB_PASSWORD,
    database: process.env.DB_NAME,
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0,
    timezone: '+07:00'
});

// Kiểm tra kết nối MySQL
const testConnection = async () => {
    try {
        const connection = await pool.getConnection();

        console.log('Care Service: Kết nối MySQL thành công!');

        connection.release();
    } catch (error) {
        console.error('Care Service: Kết nối MySQL thất bại:', error.message);
        throw error;
    }
};

module.exports = {
    pool,
    testConnection
};
