const axios = require('axios');

const client = axios.create({
    baseURL: process.env.CARE_RECORD_SERVICE_URL
        || 'http://localhost:3008',

    timeout: Number(
        process.env.SERVICE_REQUEST_TIMEOUT || 5000
    )
});

async function getConfirmedCareRecords(bookingId, token) {
    try {
        const response = await client.get(
            '/api/care-records',
            {
                params: {
                    booking_id: bookingId,
                    customer_confirmation: 1
                },

                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );

        if (
            !response.data.success
            || !Array.isArray(response.data.data)
        ) {
            throw new Error('Invalid care record response');
        }

        return response.data.data.filter(record =>
            String(record.booking_id) === String(bookingId)
            && Number(record.customer_confirmation) === 1
        );

    } catch (error) {
        const status = error.response?.status;

        const err = new Error(
            [400, 401, 403, 404].includes(status)
                ? error.response?.data?.message
                    || 'Không thể truy cập hồ sơ chăm sóc.'
                : 'Không thể kết nối Care Record Service.'
        );

        err.statusCode = [400, 401, 403, 404].includes(status)
            ? status
            : 503;

        throw err;
    }
}

module.exports = {
    getConfirmedCareRecords
};