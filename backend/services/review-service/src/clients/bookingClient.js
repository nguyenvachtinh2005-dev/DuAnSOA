const axios = require('axios');

const client = axios.create({
    baseURL: process.env.BOOKING_SERVICE_URL
        || 'http://localhost:3006',

    timeout: Number(
        process.env.SERVICE_REQUEST_TIMEOUT || 5000
    )
});

async function getBookingById(bookingId, token) {
    try {
        const response = await client.get(
            `/api/bookings/${bookingId}`,
            {
                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );

        if (!response.data.success || !response.data.data) {
            throw new Error('Invalid booking response');
        }

        return response.data.data;

    } catch (error) {
        const status = error.response?.status;

        const err = new Error(
            [400, 401, 403, 404].includes(status)
                ? error.response?.data?.message
                    || 'Không thể truy cập booking.'
                : 'Không thể lấy dữ liệu từ Booking Service.'
        );

        err.statusCode = [400, 401, 403, 404].includes(status)
            ? status
            : 503;

        throw err;
    }
}

module.exports = {
    getBookingById
};