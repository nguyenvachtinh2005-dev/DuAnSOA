const fs = require('fs').promises;
const path = require('path');
const {
  CaregiverProfile,
  CaregiverDocument,
  CaregiverService: CaregiverServiceModel,
  CaregiverServiceArea,
} = require('../models');
const { AppError } = require('../middleware/errorMiddleware');

const UPLOADS_ROOT = path.resolve(process.cwd(), 'uploads');

class CaregiverService {
  static async _getProfileOrFail(profileId) {
    const profile = await CaregiverProfile.findById(profileId);
    if (!profile) {
      throw new AppError('Không tìm thấy hồ sơ người chăm sóc', 404);
    }
    return profile;
  }

  static _assertOwnerOrAdmin(profile, currentUser) {
    if (!currentUser) {
      throw new AppError('Chưa xác thực người dùng', 401);
    }
    const isAdmin = currentUser.role === 'ADMIN';
    const isOwner = Number(profile.user_id) === Number(currentUser.id);
    if (!isAdmin && !isOwner) {
      throw new AppError('Bạn không có quyền thao tác trên hồ sơ của người khác', 403);
    }
  }

  static _assertNotAdmin(currentUser, message = 'ADMIN không được phép thực hiện thao tác này') {
    if (currentUser?.role === 'ADMIN') {
      throw new AppError(message, 403);
    }
  }

  static _normalizeNullableString(value) {
    if (value === undefined) return undefined;
    if (value === null) return null;
    const trimmed = String(value).trim();
    return trimmed === '' ? null : trimmed;
  }

  static async _removeLocalUploadIfExists(fileUrl) {
    if (!fileUrl || typeof fileUrl !== 'string' || !fileUrl.startsWith('/uploads/')) {
      return;
    }
    const relativePath = fileUrl.replace(/^\/uploads\//, '');
    const resolvedTarget = path.resolve(UPLOADS_ROOT, relativePath);
    if (!resolvedTarget.startsWith(UPLOADS_ROOT + path.sep)) {
      return;
    }
    try {
      await fs.unlink(resolvedTarget);
    } catch (err) {
      if (err.code !== 'ENOENT') {
        console.warn('[CaregiverService] Không xóa được file upload:', resolvedTarget, err.message);
      }
    }
  }

  static buildUploadedFileMeta(file) {
    if (!file) {
      throw new AppError('Thiếu file ảnh (field: file)', 400);
    }
    return {
      filename: file.filename,
      url: `/uploads/caregivers/${file.filename}`,
      size: file.size,
      mimetype: file.mimetype,
    };
  }

  static async listProfiles(query, currentUser) {
    const filter = {};
    if (query.verification_status) {
      filter.verificationStatus = String(query.verification_status).toUpperCase();
    }

    const profiles = await CaregiverProfile.findAll(filter);

    if (currentUser.role !== 'ADMIN') {
      return profiles.filter((p) => Number(p.user_id) === Number(currentUser.id));
    }

    return profiles;
  }

  static async getMyProfile(currentUser) {
    const profile = await CaregiverProfile.findByUserId(currentUser.id);
    if (!profile) {
      throw new AppError('Bạn chưa tạo hồ sơ người chăm sóc', 404);
    }
    return profile;
  }

  static async getProfileById(profileId, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);
    return profile;
  }

  static async createProfile(data, currentUser) {
    this._assertNotAdmin(currentUser, 'ADMIN không được phép tạo hồ sơ người chăm sóc');

    const targetUserId = Number(currentUser.id);

    const existing = await CaregiverProfile.findByUserId(targetUserId);
    if (existing) {
      throw new AppError('Người dùng này đã có hồ sơ người chăm sóc', 409);
    }

    return CaregiverProfile.create({
      user_id: targetUserId,
      introduction: this._normalizeNullableString(data.introduction) ?? null,
      qualification: this._normalizeNullableString(data.qualification) ?? null,
      experience_years: data.experience_years ?? 0,
      license_number: this._normalizeNullableString(data.license_number) ?? null,
      id_card_front_url: this._normalizeNullableString(data.id_card_front_url) ?? null,
      id_card_back_url: this._normalizeNullableString(data.id_card_back_url) ?? null,
      verification_status: 'PENDING',
      rejection_reason: null,
      approved_by: null,
      approved_at: null,
    });
  }

  static _normalizeUpdateProfileInput(data = {}) {
    const normalized = {};

    if (data.introduction !== undefined) {
      normalized.introduction = this._normalizeNullableString(data.introduction);
    }

    if (data.qualification !== undefined) {
      normalized.qualification = this._normalizeNullableString(data.qualification);
    }

    if (data.experience_years !== undefined) {
      if (data.experience_years === null) {
        normalized.experience_years = null;
      } else {
        const years = Number(data.experience_years);
        if (!Number.isFinite(years) || years < 0) {
          throw new AppError('Số năm kinh nghiệm phải là số lớn hơn hoặc bằng 0', 400);
        }
        normalized.experience_years = years;
      }
    }

    if (data.license_number !== undefined) {
      normalized.license_number = this._normalizeNullableString(data.license_number);
    }

    if (data.id_card_front_url !== undefined) {
      normalized.id_card_front_url = this._normalizeNullableString(data.id_card_front_url);
    }

    if (data.id_card_back_url !== undefined) {
      normalized.id_card_back_url = this._normalizeNullableString(data.id_card_back_url);
    }

    return normalized;
  }

  static async updateProfile(profileId, data, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);

    const payload = this._normalizeUpdateProfileInput(data);

    if (currentUser.role !== 'ADMIN' && profile.verification_status === 'REJECTED') {
      payload.verification_status = 'PENDING';
      payload.rejection_reason = null;
      payload.approved_by = null;
      payload.approved_at = null;
    }

    const updated = await CaregiverProfile.updateById(profileId, payload);

    if (
      payload.id_card_front_url !== undefined &&
      profile.id_card_front_url &&
      profile.id_card_front_url !== payload.id_card_front_url
    ) {
      await this._removeLocalUploadIfExists(profile.id_card_front_url);
    }

    if (
      payload.id_card_back_url !== undefined &&
      profile.id_card_back_url &&
      profile.id_card_back_url !== payload.id_card_back_url
    ) {
      await this._removeLocalUploadIfExists(profile.id_card_back_url);
    }

    return updated;
  }

  static async deleteProfile(profileId, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);

    const docs = await CaregiverDocument.findByCaregiverId(profileId);
    const deleted = await CaregiverProfile.deleteById(profileId);
    if (!deleted) {
      throw new AppError('Không thể xóa hồ sơ người chăm sóc', 400);
    }

    await this._removeLocalUploadIfExists(profile.id_card_front_url);
    await this._removeLocalUploadIfExists(profile.id_card_back_url);
    for (const doc of docs) {
      await this._removeLocalUploadIfExists(doc.document_url);
    }

    return { deleted: true, id: profileId };
  }

  static async verifyProfile(profileId, { verification_status, rejection_reason }, adminUser) {
    await this._getProfileOrFail(profileId);

    const isApproved = verification_status === 'APPROVED';
    return CaregiverProfile.updateById(profileId, {
      verification_status,
      rejection_reason: isApproved ? null : rejection_reason.trim(),
      approved_by: isApproved ? Number(adminUser.id) : null,
      approved_at: isApproved ? new Date() : null,
    });
  }

  // --- Giấy tờ (caregiver_documents) ---
  static async listDocuments(profileId, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);
    return CaregiverDocument.findByCaregiverId(profileId);
  }

  static async addDocument(profileId, data, currentUser) {
    this._assertNotAdmin(currentUser, 'ADMIN không được phép thêm bằng cấp/chứng chỉ');

    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);

    return CaregiverDocument.create({
      caregiver_id: profileId,
      document_type: String(data.document_type).trim(),
      document_code: this._normalizeNullableString(data.document_code) ?? null,
      issuer: this._normalizeNullableString(data.issuer) ?? null,
      issue_date: this._normalizeNullableString(data.issue_date) ?? null,
      expiry_date: this._normalizeNullableString(data.expiry_date) ?? null,
      document_name: String(data.document_name).trim(),
      document_url: String(data.document_url).trim(),
      verification_status: 'PENDING',
      rejection_reason: null,
      verified_at: null,
    });
  }

  static async verifyDocument(docId, { verification_status, rejection_reason }) {
    const doc = await CaregiverDocument.findById(docId);
    if (!doc) {
      throw new AppError('Không tìm thấy giấy tờ của người chăm sóc', 404);
    }

    const isApproved = verification_status === 'APPROVED';
    return CaregiverDocument.updateById(docId, {
      verification_status,
      rejection_reason: isApproved ? null : rejection_reason.trim(),
      verified_at: isApproved ? new Date() : null,
    });
  }

  static async deleteDocument(docId, currentUser) {
    this._assertNotAdmin(currentUser, 'ADMIN không được phép xoá bằng cấp/chứng chỉ');

    const doc = await CaregiverDocument.findById(docId);
    if (!doc) {
      throw new AppError('Không tìm thấy giấy tờ của người chăm sóc', 404);
    }

    const profile = await this._getProfileOrFail(doc.caregiver_id);
    this._assertOwnerOrAdmin(profile, currentUser);

    await CaregiverDocument.deleteById(docId);
    await this._removeLocalUploadIfExists(doc.document_url);
    return { deleted: true, id: docId };
  }

  // --- Dịch vụ (caregiver_services) ---
  static async listServices(profileId, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);
    return CaregiverServiceModel.findByCaregiverId(profileId);
  }

  static async addService(profileId, data, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);

    if (currentUser.role !== 'ADMIN' && profile.verification_status !== 'APPROVED') {
      throw new AppError('Hồ sơ người chăm sóc cần được duyệt (APPROVED) trước khi đăng ký dịch vụ', 400);
    }

    const existing = await CaregiverServiceModel.findByCaregiverAndService(
      profileId,
      Number(data.care_service_id)
    );
    if (existing) {
      throw new AppError('Dịch vụ này đã được liên kết với hồ sơ người chăm sóc', 409);
    }

    return CaregiverServiceModel.create({
      caregiver_id: profileId,
      care_service_id: Number(data.care_service_id),
      custom_price: data.custom_price ?? null,
    });
  }

  static async updateServicePrice(serviceLinkId, customPrice, currentUser) {
    const link = await CaregiverServiceModel.findById(serviceLinkId);
    if (!link) {
      throw new AppError('Không tìm thấy liên kết dịch vụ của người chăm sóc', 404);
    }

    const profile = await this._getProfileOrFail(link.caregiver_id);
    this._assertOwnerOrAdmin(profile, currentUser);

    return CaregiverServiceModel.updateCustomPrice(serviceLinkId, customPrice);
  }

  static async removeService(serviceLinkId, currentUser) {
    const link = await CaregiverServiceModel.findById(serviceLinkId);
    if (!link) {
      throw new AppError('Không tìm thấy liên kết dịch vụ của người chăm sóc', 404);
    }

    const profile = await this._getProfileOrFail(link.caregiver_id);
    this._assertOwnerOrAdmin(profile, currentUser);

    await CaregiverServiceModel.deleteById(serviceLinkId);
    return { deleted: true, id: serviceLinkId };
  }

  // --- Khu vực phục vụ (caregiver_service_areas) ---
  static async listAreas(profileId, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);
    return CaregiverServiceArea.findByCaregiverId(profileId);
  }

  static async addArea(profileId, data, currentUser) {
    const profile = await this._getProfileOrFail(profileId);
    this._assertOwnerOrAdmin(profile, currentUser);

    return CaregiverServiceArea.create({
      caregiver_id: profileId,
      province: data.province.trim(),
      district: data.district ? data.district.trim() : null,
    });
  }

  static async updateArea(areaId, data = {}, currentUser) {
    const area = await CaregiverServiceArea.findById(areaId);
    if (!area) {
      throw new AppError('Không tìm thấy khu vực phục vụ', 404);
    }

    const profile = await this._getProfileOrFail(area.caregiver_id);
    this._assertOwnerOrAdmin(profile, currentUser);

    const payload = {};

    if (Object.prototype.hasOwnProperty.call(data, 'province')) {
      if (data.province === null || String(data.province).trim() === '') {
        throw new AppError('Tỉnh/thành phố không được để trống', 400);
      }
      payload.province = String(data.province).trim();
    }

    if (Object.prototype.hasOwnProperty.call(data, 'district')) {
      payload.district =
        data.district === null || String(data.district).trim() === ''
          ? null
          : String(data.district).trim();
    }

    if (Object.keys(payload).length === 0) {
      throw new AppError('Không có thông tin khu vực cần cập nhật', 400);
    }

    return CaregiverServiceArea.updateById(areaId, payload);
  }

  static async removeArea(areaId, currentUser) {
    const area = await CaregiverServiceArea.findById(areaId);
    if (!area) {
      throw new AppError('Không tìm thấy khu vực phục vụ', 404);
    }

    const profile = await this._getProfileOrFail(area.caregiver_id);
    this._assertOwnerOrAdmin(profile, currentUser);

    await CaregiverServiceArea.deleteById(areaId);
    return { deleted: true, id: areaId };
  }
}

module.exports = CaregiverService;