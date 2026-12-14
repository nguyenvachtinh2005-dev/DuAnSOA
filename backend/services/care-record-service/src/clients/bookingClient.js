const axios = require('axios');
const { AppError } = require('../middleware/errorMiddleware');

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
            throw new AppError(
                'Dữ liệu trả về từ Booking Service không hợp lệ.',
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
                'Không thể truy cập thông tin booking.',
                status
            );
        }

        throw new AppError(
            'Không thể kết nối Booking Service.',
            503
        );
    }
}

module.exports = {
    getBookingById
};