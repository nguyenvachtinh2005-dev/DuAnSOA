const axios = require('axios');

const bookingClient = axios.create({
    baseURL: process.env.BOOKING_SERVICE_URL
        || 'http://localhost:3006',

    timeout: Number(
        process.env.SERVICE_REQUEST_TIMEOUT || 5000
    )
});

function createError(message, statusCode) {
    const error = new Error(message);
    error.statusCode = statusCode;
    return error;
}

async function getBookingById(bookingId, token) {
    try {
        const response = await bookingClient.get(
            `/api/bookings/${bookingId}`,
            {
                headers: {
                    Authorization: `Bearer ${token}`
                }
            }
        );

        if (!response.data.success || !response.data.data) {
            throw createError(
                'Booking Service trả về dữ liệu không hợp lệ.',
                502
            );
        }

        return response.data.data;

    } catch (error) {
        if (error.statusCode) {
            throw error;
        }

        const status = error.response?.status;

        if ([400, 401, 403, 404].includes(status)) {
            throw createError(
                error.response?.data?.message
                    || 'Không thể truy cập booking.',
                status
            );
        }

        throw createError(
            'Không thể kết nối Booking Service.',
            503
        );
    }
}

module.exports = {
    getBookingById
};