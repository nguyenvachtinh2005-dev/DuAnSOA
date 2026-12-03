const db = require('../config/database');

class CaregiverServiceAreaModel {
  static async findByCaregiverId(caregiverId) {
    const [rows] = await db.execute(
      'SELECT * FROM caregiver_service_areas WHERE caregiver_id = ? ORDER BY created_at DESC',
      [caregiverId]
    );
    return rows;
  }

  static async findById(id) {
    const [rows] = await db.execute(
      'SELECT * FROM caregiver_service_areas WHERE id = ?',
      [id]
    );
    return rows[0] || null;
  }

  static async findByArea({ province, district = null }) {
    if (district === null) {
      const [rows] = await db.execute(
        `SELECT * FROM caregiver_service_areas
         WHERE province = ? AND district IS NULL`,
        [province]
      );
      return rows;
    }

    const [rows] = await db.execute(
      `SELECT * FROM caregiver_service_areas
       WHERE province = ? AND district = ?`,
      [province, district]
    );
    return rows;
  }

  static async create(data) {
    const {
      caregiver_id,
      province,
      district = null,
    } = data;

    const [result] = await db.execute(
      `INSERT INTO caregiver_service_areas (
        caregiver_id, province, district
      ) VALUES (?, ?, ?)`,
      [caregiver_id, province, district]
    );

    return this.findById(result.insertId);
  }

  static async updateById(id, data) {
    const allowedFields = ['province', 'district'];
    const updates = [];
    const params = [];

    for (const field of allowedFields) {
      if (Object.prototype.hasOwnProperty.call(data, field)) {
        updates.push(`${field} = ?`);
        params.push(data[field]);
      }
    }

    if (updates.length === 0) {
      return this.findById(id);
    }

    params.push(id);
    await db.execute(
      `UPDATE caregiver_service_areas SET ${updates.join(', ')} WHERE id = ?`,
      params
    );

    return this.findById(id);
  }

  static async deleteById(id) {
    const [result] = await db.execute(
      'DELETE FROM caregiver_service_areas WHERE id = ?',
      [id]
    );
    return result.affectedRows > 0;
  }
}

module.exports = CaregiverServiceAreaModel;