
const validateId = (id) => {
    return /^\d+$/.test(String(id)) && Number(id) > 0;
};

const validateCategory = (data) => {
    const errors = [];

    if (!data.name || typeof data.name !== 'string' || !data.name.trim()) {
        errors.push('Tên danh mục không được để trống.');
    } else if (data.name.trim().length > 150) {
        errors.push('Tên danh mục tối đa 150 ký tự.');
    }

    if (
        data.description !== undefined &&
        data.description !== null &&
        typeof data.description !== 'string'
    ) {
        errors.push('Mô tả danh mục không hợp lệ.');
    }

    return errors;
};

const validateCareService = (data) => {
    const errors = [];

    const categoryId = Number(data.category_id);
    const price = Number(data.price_per_hour);

    if (!Number.isInteger(categoryId) || categoryId <= 0) {
        errors.push('Danh mục dịch vụ không hợp lệ.');
    }

    if (!data.name || typeof data.name !== 'string' || !data.name.trim()) {
        errors.push('Tên dịch vụ không được để trống.');
    } else if (data.name.trim().length > 200) {
        errors.push('Tên dịch vụ tối đa 200 ký tự.');
    }

    if (!Number.isFinite(price) || price < 0 || price > 9999999999.99) {
        errors.push('Giá dịch vụ không hợp lệ.');
    }

    if (
        data.description !== undefined &&
        data.description !== null &&
        typeof data.description !== 'string'
    ) {
        errors.push('Mô tả dịch vụ không hợp lệ.');
    }

    return errors;
};

const validateCategoryStatus = (value) => {
    return value === 0 || value === 1 ||
        value === true || value === false;
};

const validateServiceStatus = (value) => {
    return value === 'ACTIVE' || value === 'INACTIVE';
};

module.exports = {
    validateId,
    validateCategory,
    validateCareService,
    validateCategoryStatus,
    validateServiceStatus
};
