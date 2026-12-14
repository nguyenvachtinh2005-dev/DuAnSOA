const { AppError } = require('../middleware/errorMiddleware');

function isValidId(value) {
    return /^[1-9]\d*$/.test(String(value));
}

function isValidDateTime(value) {
    if (typeof value !== 'string') {
        return false;
    }

    if (!/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(value)) {
        return false;
    }

    const iso = value.replace(' ', 'T') + 'Z';
    const date = new Date(iso);

    return !Number.isNaN(date.getTime())
        && date.toISOString().slice(0, 19) === iso.slice(0, 19);
}

function validateIdParam(req, res, next) {
    if (!isValidId(req.params.id)) {
        return next(new AppError('ID không hợp lệ.', 400));
    }

    next();
}

function validateRecordFields(data) {
    for (const field of ['actual_start', 'actual_end']) {
        if (data[field] !== undefined
            && !isValidDateTime(data[field])) {

            throw new AppError(
                `${field} phải có định dạng YYYY-MM-DD HH:mm:ss.`
            );
        }
    }

    if (data.care_content !== undefined) {
        if (
            typeof data.care_content !== 'string'
            || !data.care_content.trim()
        ) {
            throw new AppError(
                'Nội dung chăm sóc không được để trống.'
            );
        }
    }

    for (const field of ['health_condition', 'caregiver_note']) {
        if (
            data[field] !== undefined
            && data[field] !== null
            && typeof data[field] !== 'string'
        ) {
            throw new AppError(`${field} phải là chuỗi ký tự.`);
        }
    }

    if (
        data.actual_start
        && data.actual_end
        && data.actual_end < data.actual_start
    ) {
        throw new AppError(
            'Thời gian kết thúc không được trước thời gian bắt đầu.'
        );
    }
}

function validateCreateRecord(req, res, next) {
    try {
        const data = req.body || {};

        if (!isValidId(data.assignment_id)) {
            throw new AppError('assignment_id không hợp lệ.');
        }

        if (!data.actual_start || !data.actual_end) {
            throw new AppError(
                'Vui lòng cung cấp thời gian bắt đầu và kết thúc.'
            );
        }

        if (!data.care_content) {
            throw new AppError(
                'Nội dung chăm sóc không được để trống.'
            );
        }

        validateRecordFields(data);

        next();
    } catch (error) {
        next(error);
    }
}

function validateUpdateRecord(req, res, next) {
    try {
        const data = req.body || {};

        const allowedFields = [
            'actual_start',
            'actual_end',
            'care_content',
            'health_condition',
            'caregiver_note'
        ];

        if (
            !Object.keys(data).length
            || Object.keys(data).some(
                field => !allowedFields.includes(field)
            )
        ) {
            throw new AppError(
                'Dữ liệu cập nhật không hợp lệ.'
            );
        }

        validateRecordFields(data);

        next();
    } catch (error) {
        next(error);
    }
}

module.exports = {
    validateIdParam,
    validateCreateRecord,
    validateUpdateRecord
};