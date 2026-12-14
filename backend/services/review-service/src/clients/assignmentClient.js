const axios = require('axios');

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
            throw new Error('Invalid assignment response');
        }

        return response.data.data;

    } catch (error) {
        const status = error.response?.status;

        const err = new Error(
            [400, 401, 403, 404].includes(status)
                ? error.response?.data?.message
                    || 'Không thể truy cập phân công.'
                : 'Không thể kết nối Worker Coordination Service.'
        );

        err.statusCode = [400, 401, 403, 404].includes(status)
            ? status
            : 503;

        throw err;
    }
}

module.exports = {
    getAssignmentById
};