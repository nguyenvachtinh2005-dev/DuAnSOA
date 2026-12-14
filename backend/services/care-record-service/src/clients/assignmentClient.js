const axios = require('axios');
const { AppError } = require('../middleware/errorMiddleware');

const client = axios.create({
    baseURL: process.env.WORKER_COORDINATION_SERVICE_URL
        || 'http://localhost:3007',

    timeout: Number(
        process.env.SERVICE_REQUEST_TIMEOUT || 5000
    )
});

async function getAssignmentById(assignmentId, token) {
    try {
        const response = await client.get(
            `/api/assignments/${assignmentId}`,
            {
                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );

        if (!response.data.success || !response.data.data) {
            throw new AppError(
                'Dữ liệu phân công trả về không hợp lệ.',
                502
            );
        }

        return response.data.data;
    } catch (error) {
        if (error instanceof AppError) {
            throw error;
        }

        const status = error.response?.status;

        if ([401, 403, 404].includes(status)) {
            throw new AppError(
                'Không thể truy cập thông tin phân công.',
                status
            );
        }

        throw new AppError(
            'Không thể kết nối Worker Coordination Service.',
            503
        );
    }
}

module.exports = {
    getAssignmentById
};