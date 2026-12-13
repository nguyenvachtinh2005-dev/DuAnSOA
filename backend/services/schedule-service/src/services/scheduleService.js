const db = require('../config/database');
const { AppError } = require('../middleware/errorMiddleware');

async function getCaregiverIdByUserId(userId) {
  const [rows] = await db.execute(
    'SELECT id FROM caregiver_profiles WHERE user_id = ? LIMIT 1',
    [userId]
  );
  if (!rows.length) {
    throw new AppError('Tài khoản chưa có hồ sơ người chăm sóc.', 404);
  }
  return Number(rows[0].id);
}

async function getScheduleById(scheduleId, connection = db, lock = false) {
  const [rows] = await connection.execute(
    `SELECT id, caregiver_id, work_date, start_time, end_time,
            schedule_status, note, created_at, updated_at
     FROM caregiver_schedules
     WHERE id = ?${lock ? ' FOR UPDATE' : ''}`,
    [scheduleId]
  );
  return rows[0] || null;
}

async function ensureCanManageSchedule(user, schedule) {
  if (!schedule) throw new AppError('Không tìm thấy lịch làm việc.', 404);
  if (user.role === 'ADMIN') return;
  if (user.role !== 'CAREGIVER') {
    throw new AppError('Chỉ người chăm sóc hoặc ADMIN được quản lý lịch.', 403);
  }
  const caregiverId = await getCaregiverIdByUserId(user.id);
  if (Number(schedule.caregiver_id) !== caregiverId) {
    throw new AppError('Bạn không có quyền truy cập lịch làm việc này.', 403);
  }
}

async function assertCanAccessSchedule(user, schedule) {
  await ensureCanManageSchedule(user, schedule);
}

function timeToSeconds(value) {
  const parts = String(value).split(':').map(Number);
  return parts[0] * 3600 + parts[1] * 60 + (parts[2] || 0);
}

async function checkOverlap(connection, caregiverId, workDate, startTime, endTime, excludeId = null) {
  let sql = `
    SELECT id
    FROM caregiver_schedules
    WHERE caregiver_id = ?
      AND work_date = ?
      AND start_time < ?
      AND end_time > ?`;
  const params = [caregiverId, workDate, endTime, startTime];

  if (excludeId !== null) {
    sql += ' AND id <> ?';
    params.push(excludeId);
  }

  sql += ' LIMIT 1';
  const [rows] = await connection.execute(sql, params);
  if (rows.length) {
    throw new AppError('Khung giờ bị trùng với một lịch làm việc đã tồn tại.', 409);
  }
}

async function listSchedules(user, filters = {}) {
  let sql = `
    SELECT s.id, s.caregiver_id, s.work_date, s.start_time, s.end_time,
           s.schedule_status, s.note, s.created_at, s.updated_at,
           cp.user_id AS caregiver_user_id
    FROM caregiver_schedules s
    INNER JOIN caregiver_profiles cp ON cp.id = s.caregiver_id
    WHERE 1 = 1`;
  const params = [];

  if (user.role === 'CAREGIVER') {
    const caregiverId = await getCaregiverIdByUserId(user.id);
    sql += ' AND s.caregiver_id = ?';
    params.push(caregiverId);
  } else if (user.role !== 'ADMIN') {
    throw new AppError('Chỉ người chăm sóc hoặc ADMIN được xem lịch.', 403);
  } else if (filters.caregiver_id) {
    sql += ' AND s.caregiver_id = ?';
    params.push(Number(filters.caregiver_id));
  }

  if (filters.from) {
    sql += ' AND s.work_date >= ?';
    params.push(filters.from);
  }
  if (filters.to) {
    sql += ' AND s.work_date <= ?';
    params.push(filters.to);
  }
  if (filters.schedule_status) {
    sql += ' AND s.schedule_status = ?';
    params.push(filters.schedule_status);
  }

  sql += ' ORDER BY s.work_date ASC, s.start_time ASC, s.id ASC';
  const [rows] = await db.execute(sql, params);
  return rows;
}

async function withScheduleLock(caregiverId, operation) {
  const connection = await db.getConnection();
  try {
    await connection.beginTransaction();
    const [profiles] = await connection.execute(
      'SELECT id FROM caregiver_profiles WHERE id = ? FOR UPDATE', [caregiverId]
    );
    if (!profiles.length) throw new AppError('Không tìm thấy hồ sơ người chăm sóc.', 404);
    const result = await operation(connection);
    await connection.commit();
    return result;
  } catch (error) {
    await connection.rollback();
    throw error;
  } finally {
    connection.release();
  }
}

async function checkConfirmedShifts(connection, caregiverId, current, updated) {
  const params = [caregiverId];
  const conflicts = [];
  if (updated?.schedule_status === 'UNAVAILABLE') {
    conflicts.push('(b.scheduled_start < TIMESTAMP(?, ?) AND b.scheduled_end > TIMESTAMP(?, ?))');
    params.push(updated.work_date, updated.end_time, updated.work_date, updated.start_time);
  }
  if (current?.schedule_status === 'AVAILABLE') {
    let removedCoverage = 'b.scheduled_start < TIMESTAMP(?, ?) AND b.scheduled_end > TIMESTAMP(?, ?)';
    params.push(current.work_date, current.end_time, current.work_date, current.start_time);
    if (updated?.schedule_status === 'AVAILABLE') {
      removedCoverage += ' AND (b.scheduled_start < TIMESTAMP(?, ?) OR b.scheduled_end > TIMESTAMP(?, ?))';
      params.push(updated.work_date, updated.start_time, updated.work_date, updated.end_time);
    }
    conflicts.push(`(${removedCoverage})`);
  }
  if (conflicts.length === 0) return;

  const [rows] = await connection.execute(
    `SELECT b.id
     FROM booking_assignments a
     JOIN bookings b ON b.id = a.booking_id
     WHERE a.caregiver_id = ? AND a.assignment_status = 'ACCEPTED'
       AND b.booking_status IN ('PENDING', 'CONFIRMED', 'IN_PROGRESS')
       AND (${conflicts.join(' OR ')})
     LIMIT 1`,
    params
  );
  if (rows.length) {
    throw new AppError('Khung giờ trùng với ca đã xác nhận hoặc đang thực hiện.', 409);
  }
}

async function createSchedule(user, data) {
  let caregiverId;
  if (user.role === 'CAREGIVER') {
    caregiverId = await getCaregiverIdByUserId(user.id);
  } else if (user.role === 'ADMIN') {
    caregiverId = Number(data.caregiver_id);
    if (!Number.isInteger(caregiverId) || caregiverId <= 0) {
      throw new AppError('ADMIN phải cung cấp caregiver_id là ID trong caregiver_profiles.', 400);
    }
  } else {
    throw new AppError('Chỉ người chăm sóc hoặc ADMIN được tạo lịch.', 403);
  }

  return withScheduleLock(caregiverId, async (connection) => {
    const status = data.schedule_status || 'AVAILABLE';
    await checkConfirmedShifts(connection, caregiverId, null, { ...data, schedule_status: status });
    await checkOverlap(connection, caregiverId, data.work_date, data.start_time, data.end_time);
    const [result] = await connection.execute(
      `INSERT INTO caregiver_schedules
        (caregiver_id, work_date, start_time, end_time, schedule_status, note)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [caregiverId, data.work_date, data.start_time, data.end_time, status, data.note || null]
    );
    return getScheduleById(result.insertId, connection);
  });
}

async function updateSchedule(user, scheduleId, data) {
  const schedule = await getScheduleById(scheduleId);
  await ensureCanManageSchedule(user, schedule);

  return withScheduleLock(schedule.caregiver_id, async (connection) => {
    const current = await getScheduleById(scheduleId, connection, true);
    if (!current) throw new AppError('Không tìm thấy lịch làm việc.', 404);
    const updated = {
      work_date: data.work_date ?? current.work_date,
      start_time: data.start_time ?? current.start_time,
      end_time: data.end_time ?? current.end_time,
      schedule_status: data.schedule_status ?? current.schedule_status,
      note: data.note === undefined ? current.note : data.note,
    };

    if (timeToSeconds(updated.end_time) <= timeToSeconds(updated.start_time)) {
      throw new AppError('end_time phải lớn hơn start_time trong cùng ngày.', 400);
    }

    await checkConfirmedShifts(connection, current.caregiver_id, current, updated);
    await checkOverlap(connection, current.caregiver_id, updated.work_date, updated.start_time, updated.end_time, scheduleId);
    await connection.execute(
      `UPDATE caregiver_schedules
       SET work_date = ?, start_time = ?, end_time = ?, schedule_status = ?, note = ?
       WHERE id = ?`,
      [updated.work_date, updated.start_time, updated.end_time, updated.schedule_status, updated.note, scheduleId]
    );
    return getScheduleById(scheduleId, connection);
  });
}

async function deleteSchedule(user, scheduleId) {
  const schedule = await getScheduleById(scheduleId);
  await ensureCanManageSchedule(user, schedule);
  await withScheduleLock(schedule.caregiver_id, async (connection) => {
    const current = await getScheduleById(scheduleId, connection, true);
    if (!current) throw new AppError('Không tìm thấy lịch làm việc.', 404);
    await checkConfirmedShifts(connection, current.caregiver_id, current, null);
    await connection.execute('DELETE FROM caregiver_schedules WHERE id = ?', [scheduleId]);
  });
}

module.exports = {
  listSchedules,
  getScheduleById,
  assertCanAccessSchedule,
  createSchedule,
  updateSchedule,
  deleteSchedule,
};
