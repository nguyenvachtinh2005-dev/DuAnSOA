const express = require('express');
const router = express.Router();

function getPool(req) {
  return req.app.get('dbPool') || global.dbPool;
}

function parseMySqlDateTime(input) {
  const raw = String(input || '').trim();
  const m = raw.match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})(?::(\d{2}))?$/);
  if (m) return `${m[1]} ${m[2]}:${m[3] || '00'}`;
  const now = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:00`;
}

function normalizePaymentMethod(method) {
  const v = String(method || 'CASH').toUpperCase();
  if (['CASH', 'BANK_TRANSFER', 'E_WALLET'].includes(v)) return v;
  if (v.includes('BANK') || v.includes('TRANSFER') || v.includes('CHUYEN')) return 'BANK_TRANSFER';
  if (v.includes('WALLET') || v.includes('MOMO') || v.includes('ZALO') || v.includes('VI')) return 'E_WALLET';
  return 'CASH';
}

function resolveUserId(req) {
  const raw =
    req.header('x-user-id') ||
    req.query.userId ||
    req.query.user_id ||
    req.body?.user_id ||
    req.body?.customer_id ||
    1;
  const parsed = Number(raw);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : 1;
}

async function ensureSupportNotesTable(pool) {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS booking_support_notes (
      id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
      user_id BIGINT NOT NULL DEFAULT 1,
      booking_id VARCHAR(64) NULL,
      client_note_id VARCHAR(128) NOT NULL,
      title VARCHAR(255) NOT NULL DEFAULT 'Yêu cầu hỗ trợ / ghi chú ca',
      body TEXT NOT NULL,
      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (id),
      UNIQUE KEY uq_client_note_id (client_note_id),
      KEY idx_user_created (user_id, created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);
}

function formatBookingRow(row) {
  const rawNote = String(row.raw_note || '').trim();
  const parts = rawNote ? rawNote.split(' | ').map((p) => p.trim()) : [];

  let serviceName = row.db_service_name || 'Dịch vụ chăm sóc';
  let optionTitle = '';
  let timeSlot = row.fallback_time_slot || '';
  let note = rawNote;

  if (parts.length > 0 && parts[0].startsWith('SVC:')) {
    const customSvc = parts[0].slice(4).trim();
    if (customSvc) serviceName = customSvc;
    optionTitle = parts[1] || '';
    timeSlot = parts[2] || timeSlot;
    note = parts.slice(3).join(' | ');
  } else if (parts.length > 0) {
    optionTitle = parts[0] || '';
    timeSlot = parts[1] || timeSlot;
    note = parts.slice(2).join(' | ');
  }

  return {
    id: String(row.id),
    service_name: serviceName,
    option_title: optionTitle,
    time_slot: timeSlot,
    recipient_name: row.recipient_name || '',
    address: row.address || '',
    start_date_time: row.start_date_time || '',
    note,
    estimated_cost: Number(row.estimated_cost || 0),
    status: row.status,
    payment_method: row.payment_method || 'CASH',
    payment_status: row.payment_status || 'UNPAID',
    caregiver_name: row.caregiver_name || null,
  };
}

router.get('/api/notifications/support', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    await ensureSupportNotesTable(pool);
    const userId = resolveUserId(req);
    const [rows] = await pool.query(
      `SELECT id, user_id, booking_id, client_note_id, title, body,
              DATE_FORMAT(created_at, '%Y-%m-%d %H:%i') AS created_at
       FROM booking_support_notes
       WHERE user_id = ?
       ORDER BY id DESC
       LIMIT 100`,
      [userId]
    );
    return res.json({ notes: rows });
  } catch (err) {
    console.error('GET /api/notifications/support error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.post('/api/notifications/support', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    await ensureSupportNotesTable(pool);
    const userId = resolveUserId(req);
    const bookingIdRaw = req.body?.booking_id;
    const bookingId =
      bookingIdRaw === null || bookingIdRaw === undefined || String(bookingIdRaw).trim() === ''
        ? null
        : String(bookingIdRaw).trim();
    const clientNoteId = String(req.body?.client_note_id || `note-${Date.now()}`).trim();
    const title = String(req.body?.title || 'Yêu cầu hỗ trợ / ghi chú ca').trim();
    const body = String(req.body?.body || '').trim();

    if (!body) {
      return res.status(400).json({ message: 'Noi dung ghi chu khong duoc de trong' });
    }

    await pool.query(
      `INSERT INTO booking_support_notes (user_id, booking_id, client_note_id, title, body)
       VALUES (?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         booking_id = VALUES(booking_id),
         title = VALUES(title),
         body = VALUES(body)`,
      [userId, bookingId, clientNoteId, title, body]
    );

    const numericBookingId = bookingId ? Number(String(bookingId).replace(/\D/g, '')) : 0;
    if (Number.isInteger(numericBookingId) && numericBookingId > 0) {
      try {
        const [bRows] = await pool.query(
          'SELECT booking_status FROM bookings WHERE id = ? AND customer_id = ? LIMIT 1',
          [numericBookingId, userId]
        );
        if (bRows.length > 0) {
          await pool.query(
            `INSERT INTO booking_status_history (booking_id, old_status, new_status, changed_by, note)
             VALUES (?, ?, ?, ?, ?)`,
            [
              numericBookingId,
              bRows[0].booking_status,
              bRows[0].booking_status,
              userId,
              `Ho tro: ${body.slice(0, 220)}`,
            ]
          );
        }
      } catch (_) {}
    }

    return res.status(201).json({
      client_note_id: clientNoteId,
      user_id: userId,
      booking_id: bookingId,
      status: 'SAVED',
      message: 'Da luu ghi chu ho tro vao DB',
    });
  } catch (err) {
    console.error('POST /api/notifications/support error:', err);
    return res.status(500).json({ message: 'Loi luu ghi chu ho tro', error: err.message });
  }
});

router.get('/api/care-recipients', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const customerId = resolveUserId(req);
    const [rows] = await pool.query(
      `SELECT CAST(id AS CHAR) AS id, full_name, emergency_contact_phone AS phone, relationship, medical_notes, 0 AS is_custom
       FROM care_recipients
       WHERE customer_id = ?
       ORDER BY id DESC`,
      [customerId]
    );
    return res.json(rows);
  } catch (err) {
    console.error('GET /api/care-recipients error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.post('/api/care-recipients', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const customerId = resolveUserId(req);
    const body = req.body || {};

    const fullName = String(body.full_name || body.fullName || '').trim();
    if (!fullName) {
      return res.status(400).json({ message: 'full_name khong duoc de trong' });
    }

    const relationship = String(body.relationship || 'Nguoi than').trim() || 'Nguoi than';
    const phoneRaw = body.emergency_contact_phone ?? body.phone ?? null;
    const emergencyPhone = phoneRaw && String(phoneRaw).trim() ? String(phoneRaw).trim() : null;
    const medicalNotesRaw = body.medical_notes ?? body.medicalNotes ?? body.note ?? null;
    const medicalNotes = medicalNotesRaw && String(medicalNotesRaw).trim() ? String(medicalNotesRaw).trim() : null;
    const emergencyNameRaw = body.emergency_contact_name ?? body.emergencyContactName ?? null;
    const emergencyName = emergencyNameRaw && String(emergencyNameRaw).trim() ? String(emergencyNameRaw).trim() : null;
    const dateOfBirthRaw = body.date_of_birth ?? body.dateOfBirth ?? null;
    const dateOfBirth = dateOfBirthRaw && String(dateOfBirthRaw).trim() ? String(dateOfBirthRaw).trim() : null;
    const genderRaw = body.gender ? String(body.gender).toUpperCase() : null;
    const gender = ['MALE', 'FEMALE', 'OTHER'].includes(genderRaw) ? genderRaw : null;

    // Tránh tạo trùng nếu đã có cùng customer_id + full_name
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

    return res.status(201).json(rows[0] || {
      id: String(recipientId),
      full_name: fullName,
      phone: emergencyPhone,
      relationship,
      medical_notes: medicalNotes,
      is_custom: 0,
    });
  } catch (err) {
    console.error('POST /api/care-recipients error:', err);
    return res.status(500).json({ message: 'Loi luu nguoi than', error: err.message });
  }
});

router.get('/api/caregivers', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const serviceFilter = String(
      req.query.serviceName || req.query.service_name || req.query.specialty || ''
    ).trim();

    const baseSql = `
      SELECT CAST(cp.user_id AS CHAR) AS id, up.full_name, up.phone,
              COALESCE(cp.qualification, cp.introduction, 'Cham soc tai nha') AS specialty,
              0 AS is_custom
       FROM caregiver_profiles cp
       INNER JOIN user_profiles up ON up.user_id = cp.user_id
       WHERE cp.verification_status = 'APPROVED'
    `;

    if (serviceFilter) {
      const [filtered] = await pool.query(
        `${baseSql}
         AND (
           LOWER(COALESCE(cp.qualification, '')) LIKE LOWER(?)
           OR LOWER(COALESCE(cp.introduction, '')) LIKE LOWER(?)
         )
         ORDER BY cp.experience_years DESC, cp.id ASC`,
        [`%${serviceFilter}%`, `%${serviceFilter}%`]
      );
      if (filtered.length > 0) {
        return res.json(filtered);
      }
    }

    const [rows] = await pool.query(
      `${baseSql} ORDER BY cp.experience_years DESC, cp.id ASC`
    );
    return res.json(rows);
  } catch (err) {
    console.error('GET /api/caregivers error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.get('/api/bookings', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const customerId = resolveUserId(req);
    const [rows] = await pool.query(
      `SELECT
         CAST(b.id AS CHAR) AS id,
         COALESCE(cs.name, 'Dịch vụ chăm sóc') AS db_service_name,
         DATE_FORMAT(b.scheduled_start, '%H:%i') AS fallback_time_slot,
         COALESCE(cr.full_name, '') AS recipient_name,
         COALESCE(ua.detail_address, '') AS address,
         DATE_FORMAT(b.scheduled_start, '%Y-%m-%d %H:%i') AS start_date_time,
         COALESCE(b.customer_note, '') AS raw_note,
         CAST(COALESCE(b.total_amount, 0) AS UNSIGNED) AS estimated_cost,
         CASE
           WHEN b.booking_status = 'COMPLETED' THEN 'COMPLETED'
           WHEN b.booking_status IN ('CONFIRMED', 'IN_PROGRESS') THEN 'CONFIRMED'
           WHEN ba.assignment_status IN ('ASSIGNED', 'ACCEPTED', 'MATCHED') THEN 'MATCHED'
           WHEN b.booking_status IN ('PENDING', 'SEARCHING_CAREGIVER') THEN 'WAITING_MATCH'
           ELSE 'BEFORE_BOOKING'
         END AS status,
         COALESCE(lp.payment_method, 'CASH') AS payment_method,
         COALESCE(lp.payment_status, 'UNPAID') AS payment_status,
         up.full_name AS caregiver_name
       FROM bookings b
       LEFT JOIN care_services cs ON cs.id = b.care_service_id
       LEFT JOIN care_recipients cr ON cr.id = b.recipient_id
       LEFT JOIN user_addresses ua ON ua.id = b.address_id
       LEFT JOIN (
         SELECT p1.booking_id, p1.payment_method, p1.payment_status, p1.amount
         FROM payments p1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM payments
           GROUP BY booking_id
         ) p2 ON p1.booking_id = p2.booking_id AND p1.id = p2.max_id
       ) lp ON lp.booking_id = b.id
       LEFT JOIN (
         SELECT ba1.booking_id, ba1.caregiver_id, ba1.assignment_status
         FROM booking_assignments ba1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM booking_assignments
           GROUP BY booking_id
         ) ba2 ON ba1.booking_id = ba2.booking_id AND ba1.id = ba2.max_id
       ) ba ON ba.booking_id = b.id
       LEFT JOIN user_profiles up ON up.user_id = ba.caregiver_id
       WHERE b.customer_id = ?
       ORDER BY b.id DESC`,
      [customerId]
    );
    return res.json(rows.map(formatBookingRow));
  } catch (err) {
    console.error('GET /api/bookings error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.get('/api/payments/pending', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const customerId = resolveUserId(req);
    const [rows] = await pool.query(
      `SELECT
         CAST(b.id AS CHAR) AS id,
         COALESCE(cs.name, 'Dịch vụ chăm sóc') AS db_service_name,
         DATE_FORMAT(b.scheduled_start, '%H:%i') AS fallback_time_slot,
         COALESCE(cr.full_name, '') AS recipient_name,
         COALESCE(ua.detail_address, '') AS address,
         DATE_FORMAT(b.scheduled_start, '%Y-%m-%d %H:%i') AS start_date_time,
         COALESCE(b.customer_note, '') AS raw_note,
         CAST(COALESCE(lp.amount, b.total_amount, 0) AS UNSIGNED) AS estimated_cost,
         CASE
           WHEN b.booking_status = 'COMPLETED' THEN 'COMPLETED'
           WHEN b.booking_status IN ('CONFIRMED', 'IN_PROGRESS') THEN 'CONFIRMED'
           ELSE 'WAITING_MATCH'
         END AS status,
         COALESCE(lp.payment_method, 'CASH') AS payment_method,
         COALESCE(lp.payment_status, 'PENDING') AS payment_status,
         up.full_name AS caregiver_name
       FROM bookings b
       LEFT JOIN (
         SELECT p1.booking_id, p1.payment_method, p1.payment_status, p1.amount, p1.id
         FROM payments p1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM payments
           GROUP BY booking_id
         ) p2 ON p1.booking_id = p2.booking_id AND p1.id = p2.max_id
       ) lp ON lp.booking_id = b.id
       LEFT JOIN care_services cs ON cs.id = b.care_service_id
       LEFT JOIN care_recipients cr ON cr.id = b.recipient_id
       LEFT JOIN user_addresses ua ON ua.id = b.address_id
       LEFT JOIN (
         SELECT ba1.booking_id, ba1.caregiver_id
         FROM booking_assignments ba1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM booking_assignments
           GROUP BY booking_id
         ) ba2 ON ba1.booking_id = ba2.booking_id AND ba1.id = ba2.max_id
       ) ba ON ba.booking_id = b.id
       LEFT JOIN user_profiles up ON up.user_id = ba.caregiver_id
       WHERE b.customer_id = ?
         AND UPPER(COALESCE(lp.payment_status, 'PENDING')) NOT IN ('PAID', 'COMPLETED', 'SUCCESS')
       ORDER BY b.id DESC`,
      [customerId]
    );
    return res.json(rows.map(formatBookingRow));
  } catch (err) {
    console.error('GET /api/payments/pending error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.get('/api/payments/history', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });
  try {
    const customerId = resolveUserId(req);
    const [rows] = await pool.query(
      `SELECT
         CAST(b.id AS CHAR) AS id,
         COALESCE(cs.name, 'Dịch vụ chăm sóc') AS db_service_name,
         DATE_FORMAT(b.scheduled_start, '%H:%i') AS fallback_time_slot,
         COALESCE(cr.full_name, '') AS recipient_name,
         COALESCE(ua.detail_address, '') AS address,
         DATE_FORMAT(b.scheduled_start, '%Y-%m-%d %H:%i') AS start_date_time,
         COALESCE(b.customer_note, '') AS raw_note,
         CAST(COALESCE(lp.amount, b.total_amount, 0) AS UNSIGNED) AS estimated_cost,
         CASE
           WHEN b.booking_status = 'COMPLETED' THEN 'COMPLETED'
           ELSE 'CONFIRMED'
         END AS status,
         COALESCE(lp.payment_method, 'CASH') AS payment_method,
         lp.payment_status AS payment_status,
         up.full_name AS caregiver_name
       FROM bookings b
       INNER JOIN (
         SELECT p1.booking_id, p1.payment_method, p1.payment_status, p1.amount, p1.id
         FROM payments p1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM payments
           GROUP BY booking_id
         ) p2 ON p1.booking_id = p2.booking_id AND p1.id = p2.max_id
       ) lp ON lp.booking_id = b.id
       LEFT JOIN care_services cs ON cs.id = b.care_service_id
       LEFT JOIN care_recipients cr ON cr.id = b.recipient_id
       LEFT JOIN user_addresses ua ON ua.id = b.address_id
       LEFT JOIN (
         SELECT ba1.booking_id, ba1.caregiver_id
         FROM booking_assignments ba1
         INNER JOIN (
           SELECT booking_id, MAX(id) AS max_id
           FROM booking_assignments
           GROUP BY booking_id
         ) ba2 ON ba1.booking_id = ba2.booking_id AND ba1.id = ba2.max_id
       ) ba ON ba.booking_id = b.id
       LEFT JOIN user_profiles up ON up.user_id = ba.caregiver_id
       WHERE b.customer_id = ?
         AND UPPER(lp.payment_status) IN ('PAID', 'COMPLETED', 'SUCCESS')
       ORDER BY b.id DESC, lp.id DESC`,
      [customerId]
    );
    return res.json(rows.map(formatBookingRow));
  } catch (err) {
    console.error('GET /api/payments/history error:', err);
    return res.status(500).json({ message: err.message });
  }
});

router.post('/api/payments/confirm', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });

  const conn = await pool.getConnection();
  try {
    const customerId = resolveUserId(req);
    const bookingId = Number(req.body?.booking_id);
    const payMethod = normalizePaymentMethod(req.body?.payment_method);

    if (!Number.isInteger(bookingId) || bookingId <= 0) {
      return res.status(400).json({ message: 'booking_id khong hop le' });
    }

    await conn.beginTransaction();

    const [bookingRows] = await conn.query(
      'SELECT id, total_amount, booking_status FROM bookings WHERE id = ? AND customer_id = ? LIMIT 1',
      [bookingId, customerId]
    );
    if (!bookingRows.length) {
      await conn.rollback();
      return res.status(404).json({ message: 'Khong tim thay don dat lich' });
    }

    const totalAmount = Number(bookingRows[0].total_amount || 0);
    const [payRows] = await conn.query(
      'SELECT id FROM payments WHERE booking_id = ? ORDER BY id DESC LIMIT 1',
      [bookingId]
    );

    if (payRows.length > 0) {
      await conn.query(
        `UPDATE payments
         SET payment_method = ?, payment_status = 'PAID', paid_at = NOW()
         WHERE id = ?`,
        [payMethod, payRows[0].id]
      );
    } else {
      await conn.query(
        `INSERT INTO payments (booking_id, customer_id, amount, payment_method, payment_status, paid_at)
         VALUES (?, ?, ?, ?, 'PAID', NOW())`,
        [bookingId, customerId, totalAmount, payMethod]
      );
    }

    await conn.query(
      `UPDATE bookings
       SET booking_status = CASE
         WHEN booking_status = 'COMPLETED' THEN 'COMPLETED'
         ELSE 'CONFIRMED'
       END
       WHERE id = ? AND customer_id = ?`,
      [bookingId, customerId]
    );

    await conn.query(
      `INSERT INTO booking_status_history (booking_id, old_status, new_status, changed_by, note)
       VALUES (?, ?, 'CONFIRMED', ?, ?)`,
      [bookingId, bookingRows[0].booking_status, customerId, `Xac nhan thanh toan (${payMethod})`]
    );

    await conn.commit();
    return res.json({
      booking_id: String(bookingId),
      payment_method: payMethod,
      payment_status: 'PAID',
      booking_status: bookingRows[0].booking_status === 'COMPLETED' ? 'COMPLETED' : 'CONFIRMED',
      message: 'Da cap nhat thanh toan thanh cong',
    });
  } catch (err) {
    await conn.rollback();
    console.error('POST /api/payments/confirm error:', err);
    return res.status(500).json({ message: 'Loi xac nhan thanh toan', error: err.message });
  } finally {
    conn.release();
  }
});

router.post('/api/bookings/dispatch-caregiver', async (req, res) => {
  const pool = getPool(req);
  if (!pool) return res.status(500).json({ message: 'Chua cau hinh dbPool' });

  const conn = await pool.getConnection();
  try {
    const customerId = resolveUserId(req);
    const {
      service_name,
      option_title,
      time_slot,
      recipient_name,
      address,
      start_date_time,
      note,
      estimated_cost,
      payment_method,
      caregiver_id,
      new_caregiver,
    } = req.body || {};

    await conn.beginTransaction();

    let recipientId = null;
    const cleanRecipient = String(recipient_name || '').trim();
    if (cleanRecipient) {
      const [existing] = await conn.query(
        'SELECT id FROM care_recipients WHERE customer_id = ? AND LOWER(TRIM(full_name)) = LOWER(TRIM(?)) LIMIT 1',
        [customerId, cleanRecipient]
      );
      if (existing.length > 0) {
        recipientId = existing[0].id;
      } else {
        const [insRec] = await conn.query(
          "INSERT INTO care_recipients (customer_id, full_name, relationship, medical_notes) VALUES (?, ?, 'Nguoi than', ?)",
          [customerId, cleanRecipient, note || null]
        );
        recipientId = insRec.insertId;
      }
    }
    if (!recipientId) {
      const [anyRec] = await conn.query(
        'SELECT id FROM care_recipients WHERE customer_id = ? ORDER BY id ASC LIMIT 1',
        [customerId]
      );
      if (anyRec.length > 0) {
        recipientId = anyRec[0].id;
      } else {
        const [insFallbackRec] = await conn.query(
          "INSERT INTO care_recipients (customer_id, full_name, relationship, medical_notes) VALUES (?, ?, 'Nguoi than', ?)",
          [customerId, 'Nguoi nhan mac dinh', note || null]
        );
        recipientId = insFallbackRec.insertId;
      }
    }

    let addressId = null;
    const cleanAddress = String(address || '').trim();
    if (cleanAddress) {
      const [addrRows] = await conn.query(
        'SELECT id FROM user_addresses WHERE user_id = ? AND LOWER(TRIM(detail_address)) = LOWER(TRIM(?)) LIMIT 1',
        [customerId, cleanAddress]
      );
      if (addrRows.length > 0) {
        addressId = addrRows[0].id;
      } else {
        const [insAddr] = await conn.query(
          "INSERT INTO user_addresses (user_id, recipient_id, address_name, detail_address, province, is_default) VALUES (?, ?, 'Dia chi dat lich', ?, 'Gia Lai', 0)",
          [customerId, recipientId, cleanAddress]
        );
        addressId = insAddr.insertId;
      }
    }
    if (!addressId) {
      const [anyAddr] = await conn.query(
        'SELECT id FROM user_addresses WHERE user_id = ? ORDER BY id ASC LIMIT 1',
        [customerId]
      );
      if (anyAddr.length > 0) {
        addressId = anyAddr[0].id;
      } else {
        const [insFallbackAddr] = await conn.query(
          "INSERT INTO user_addresses (user_id, recipient_id, address_name, detail_address, province, is_default) VALUES (?, ?, 'Nha rieng', '01 Nguyen Van Cu, Quy Nhon', 'Gia Lai', 1)",
          [customerId, recipientId]
        );
        addressId = insFallbackAddr.insertId;
      }
    }

    let careServiceId = null;
    const cleanService = String(service_name || '').trim();
    if (cleanService) {
      try {
        const [svcRows] = await conn.query(
          'SELECT id FROM care_services WHERE name LIKE ? LIMIT 1',
          [`%${cleanService}%`]
        );
        if (svcRows.length > 0) careServiceId = svcRows[0].id;
      } catch (_) {}
    }
    if (!careServiceId) {
      const [anySvc] = await conn.query('SELECT id FROM care_services ORDER BY id ASC LIMIT 1');
      if (anySvc.length > 0) careServiceId = anySvc[0].id;
    }
    if (!careServiceId) {
      throw new Error('Bang care_services chua co du lieu de gan care_service_id');
    }

    const scheduledStart = parseMySqlDateTime(start_date_time);
    const durationHours = 2.0;
    const startMs = Date.parse(scheduledStart.replace(' ', 'T')) || Date.now();
    const endDate = new Date(startMs + durationHours * 3600 * 1000);
    const pad = (n) => String(n).padStart(2, '0');
    const scheduledEnd = `${endDate.getFullYear()}-${pad(endDate.getMonth() + 1)}-${pad(endDate.getDate())} ${pad(endDate.getHours())}:${pad(endDate.getMinutes())}:00`;
    const totalAmount = Number(estimated_cost || 0);
    const unitPrice = totalAmount > 0 ? Number((totalAmount / durationHours).toFixed(2)) : 0;

    const noteParts = [
      cleanService ? `SVC:${cleanService}` : '',
      String(option_title || '').trim(),
      String(time_slot || '').trim(),
      String(note || '').trim(),
    ].filter(Boolean).join(' | ');

    const [insBooking] = await conn.query(
      `INSERT INTO bookings (
         customer_id, recipient_id, address_id, care_service_id,
         scheduled_start, scheduled_end, duration_hours, unit_price,
         total_amount, booking_status, customer_note
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?)`,
      [
        customerId,
        recipientId,
        addressId,
        careServiceId,
        scheduledStart,
        scheduledEnd,
        durationHours,
        unitPrice,
        totalAmount,
        noteParts || null,
      ]
    );
    const bookingId = insBooking.insertId;

    const historyNote = new_caregiver && new_caregiver.full_name
      ? `Yeu cau ghep nguoi cham soc moi: ${new_caregiver.full_name}`
      : 'Khach dat lich va tim nguoi cham soc';
    await conn.query(
      "INSERT INTO booking_status_history (booking_id, old_status, new_status, changed_by, note) VALUES (?, NULL, 'PENDING', ?, ?)",
      [bookingId, customerId, historyNote]
    );

    const payMethod = normalizePaymentMethod(payment_method);
    await conn.query(
      "INSERT INTO payments (booking_id, customer_id, amount, payment_method, payment_status) VALUES (?, ?, ?, ?, 'PENDING')",
      [bookingId, customerId, totalAmount, payMethod]
    );

    let assignedCaregiver = null;
    if (caregiver_id && !new_caregiver) {
      const cgUserId = Number(String(caregiver_id).replace(/\D/g, ''));
      if (cgUserId > 0) {
        const [cgRows] = await conn.query(
          `SELECT CAST(cp.user_id AS CHAR) AS id, up.full_name, up.phone,
                  COALESCE(cp.qualification, cp.introduction, 'Cham soc tai nha') AS specialty
           FROM caregiver_profiles cp
           INNER JOIN user_profiles up ON up.user_id = cp.user_id
           WHERE cp.user_id = ? LIMIT 1`,
          [cgUserId]
        );
        if (cgRows.length > 0) {
          await conn.query(
            "INSERT INTO booking_assignments (booking_id, caregiver_id, assigned_by, assignment_status, note) VALUES (?, ?, ?, 'ASSIGNED', 'Dieu phoi tu app')",
            [bookingId, cgUserId, customerId]
          );
          assignedCaregiver = { ...cgRows[0], is_custom: false };
        }
      }
    } else if (new_caregiver && String(new_caregiver.full_name || '').trim()) {
      assignedCaregiver = {
        id: `cg-custom-${bookingId}`,
        full_name: String(new_caregiver.full_name).trim(),
        phone: new_caregiver.phone ? String(new_caregiver.phone).trim() : null,
        specialty: new_caregiver.specialty || 'Nguoi cham soc do khach them',
        is_custom: true,
      };
    }

    await conn.commit();
    return res.status(201).json({
      booking_id: String(bookingId),
      status: 'PENDING',
      assigned_caregiver: assignedCaregiver,
      message: 'Da tao don va gui yeu cau tim nguoi cham soc',
    });
  } catch (err) {
    await conn.rollback();
    console.error('POST /api/bookings/dispatch-caregiver error:', err);
    return res.status(500).json({ message: 'Loi xu ly dat lich & dieu phoi', error: err.message });
  } finally {
    conn.release();
  }
});

module.exports = router;