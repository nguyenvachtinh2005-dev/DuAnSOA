require('dotenv').config();
const express = require('express');
const mysql = require('mysql2/promise');
const cors = require('cors');
const bookingDispatchRoutes = require('./routes/bookingDispatch.routes');

const app = express();
app.use(cors());
app.use(express.json());

const pool = mysql.createPool({
  host: process.env.DB_HOST || '127.0.0.1',
  port: Number(process.env.DB_PORT || 3306),
  user: process.env.DB_USER || 'root',
  password: process.env.DB_PASSWORD || '',
  database: process.env.DB_NAME || 'soa_homecare_db',
  waitForConnections: true,
  connectionLimit: 10,
  dateStrings: true, // Giữ DATE dạng 'YYYY-MM-DD', tránh lệch múi giờ
});

app.set('dbPool', pool);

const ALLOWED_GENDERS = new Set(['MALE', 'FEMALE', 'OTHER']);

function resolveUserId(req) {
  const headerId = req.header('x-user-id');
  const raw =
    headerId ??
    req.query.userId ??
    req.query.user_id ??
    req.body?.user_id ??
    req.body?.customer_id ??
    1;
  const id = Number(raw);
  return Number.isInteger(id) && id > 0 ? id : null;
}

// Health check
app.get('/health', async (req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ status: 'ok', service: 'account-service', port: 3002 });
  } catch (err) {
    res.status(500).json({ status: 'error', message: err.message });
  }
});

// GET /api/profile/me
app.get('/api/profile/me', async (req, res) => {
  const userId = resolveUserId(req);
  if (!userId) return res.status(400).json({ message: 'Invalid user id' });

  try {
    const [rows] = await pool.query(
      `SELECT user_id, full_name, phone, date_of_birth, gender, avatar_url, created_at, updated_at
       FROM user_profiles
       WHERE user_id = ?`,
      [userId]
    );
    if (!rows.length) {
      return res.status(404).json({ message: 'Profile not found' });
    }
    return res.json({ data: rows[0] });
  } catch (err) {
    return res.status(500).json({ message: err.message });
  }
});

// GET /api/profile/me/:userId (khớp Retrofit gọi getProfileMe(userId))
app.get('/api/profile/me/:userId', async (req, res) => {
  const userId = Number(req.params.userId);
  if (!Number.isInteger(userId) || userId <= 0) {
    return res.status(400).json({ message: 'Invalid user id' });
  }

  try {
    const [rows] = await pool.query(
      `SELECT user_id, full_name, phone, date_of_birth, gender, avatar_url, created_at, updated_at
       FROM user_profiles
       WHERE user_id = ?`,
      [userId]
    );
    if (!rows.length) {
      return res.status(404).json({ message: 'Profile not found' });
    }
    return res.json({ data: rows[0] });
  } catch (err) {
    return res.status(500).json({ message: err.message });
  }
});

// PUT /api/profile/me (cập nhật hồ sơ; nếu chưa có dòng thì báo 404 để tránh tạo lệch user_id)
app.put('/api/profile/me', async (req, res) => {
  const userId = resolveUserId(req);
  if (!userId) return res.status(400).json({ message: 'Invalid user id' });

  const { full_name, phone, date_of_birth, gender, avatar_url } = req.body || {};

  if (gender !== undefined && gender !== null && !ALLOWED_GENDERS.has(gender)) {
    return res.status(400).json({ message: 'Invalid gender (MALE, FEMALE, OTHER)' });
  }

  try {
    const [existing] = await pool.query(
      'SELECT user_id FROM user_profiles WHERE user_id = ?',
      [userId]
    );
    if (!existing.length) {
      return res.status(404).json({ message: 'Profile not found' });
    }

    await pool.query(
      `UPDATE user_profiles
       SET full_name = COALESCE(?, full_name),
           phone = ?,
           date_of_birth = ?,
           gender = ?,
           avatar_url = ?
       WHERE user_id = ?`,
      [
        full_name !== undefined ? String(full_name).trim() : null,
        phone !== undefined ? (phone === '' ? null : phone) : null,
        date_of_birth !== undefined ? (date_of_birth === '' ? null : date_of_birth) : null,
        gender !== undefined ? gender : null,
        avatar_url !== undefined ? (avatar_url === '' ? null : avatar_url) : null,
        userId,
      ]
    );

    const [rows] = await pool.query(
      `SELECT user_id, full_name, phone, date_of_birth, gender, avatar_url, created_at, updated_at
       FROM user_profiles
       WHERE user_id = ?`,
      [userId]
    );
    return res.json({ data: rows[0] });
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(409).json({ message: 'Phone number already exists' });
    }
    return res.status(500).json({ message: err.message });
  }
});

// POST /api/care-recipients (lưu/cập nhật người thân vào bảng care_recipients trong MySQL/XAMPP)
app.post('/api/care-recipients', async (req, res) => {
  const customerId = resolveUserId(req);
  if (!customerId) return res.status(400).json({ message: 'Invalid customer_id' });

  const body = req.body || {};
  const fullName = String(body.full_name || body.fullName || '').trim();
  if (!fullName) {
    return res.status(400).json({ message: 'full_name is required' });
  }

  const relationship = String(body.relationship || 'Nguoi than').trim() || 'Nguoi than';
  const phoneRaw = body.emergency_contact_phone ?? body.phone ?? null;
  const emergencyPhone = phoneRaw && String(phoneRaw).trim() ? String(phoneRaw).trim() : null;
  const emergencyNameRaw = body.emergency_contact_name ?? body.emergencyContactName ?? null;
  const emergencyName = emergencyNameRaw && String(emergencyNameRaw).trim() ? String(emergencyNameRaw).trim() : null;
  const medicalNotesRaw = body.medical_notes ?? body.medicalNotes ?? body.note ?? null;
  const medicalNotes = medicalNotesRaw && String(medicalNotesRaw).trim() ? String(medicalNotesRaw).trim() : null;
  const dateOfBirthRaw = body.date_of_birth ?? body.dateOfBirth ?? null;
  const dateOfBirth = dateOfBirthRaw && String(dateOfBirthRaw).trim() ? String(dateOfBirthRaw).trim() : null;
  const genderRaw = body.gender ? String(body.gender).toUpperCase() : null;
  const gender = ALLOWED_GENDERS.has(genderRaw) ? genderRaw : null;

  try {
    const [existing] = await pool.query(
      `SELECT id FROM care_recipients
       WHERE customer_id = ? AND LOWER(TRIM(full_name)) = LOWER(TRIM(?))
       LIMIT 1`,
      [customerId, fullName]
    );

    let recipientId;
    if (existing.length > 0) {
      recipientId = existing[0].id;
      await pool.query(
        `UPDATE care_recipients
         SET relationship = ?,
             emergency_contact_phone = COALESCE(?, emergency_contact_phone),
             emergency_contact_name = COALESCE(?, emergency_contact_name),
             medical_notes = COALESCE(?, medical_notes),
             date_of_birth = COALESCE(?, date_of_birth),
             gender = COALESCE(?, gender)
         WHERE id = ? AND customer_id = ?`,
        [relationship, emergencyPhone, emergencyName, medicalNotes, dateOfBirth, gender, recipientId, customerId]
      );
    } else {
      const [ins] = await pool.query(
        `INSERT INTO care_recipients (
           customer_id, full_name, relationship, date_of_birth, gender,
           medical_notes, emergency_contact_name, emergency_contact_phone
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        [customerId, fullName, relationship, dateOfBirth, gender, medicalNotes, emergencyName, emergencyPhone]
      );
      recipientId = ins.insertId;
    }

    const [rows] = await pool.query(
      `SELECT CAST(id AS CHAR) AS id, full_name, emergency_contact_phone AS phone, relationship, medical_notes, 0 AS is_custom
       FROM care_recipients
       WHERE id = ? AND customer_id = ?
       LIMIT 1`,
      [recipientId, customerId]
    );

    return res.status(201).json(
      rows[0] || {
        id: String(recipientId),
        full_name: fullName,
        phone: emergencyPhone,
        relationship,
        medical_notes: medicalNotes,
        is_custom: 0,
      }
    );
  } catch (err) {
    console.error('POST /api/care-recipients error:', err);
    return res.status(500).json({ message: err.message });
  }
});

// Routes đặt lịch & điều phối
app.use('/', bookingDispatchRoutes);

const port = Number(process.env.PORT || 3002);
app.listen(port, '0.0.0.0', () => {
  console.log(`Account Service listening on http://0.0.0.0:${port}`);
});