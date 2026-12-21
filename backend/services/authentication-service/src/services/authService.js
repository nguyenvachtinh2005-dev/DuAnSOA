const db = require('../config/database');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');

function signAccessToken(user) {
    return jwt.sign(
        {
            userId: user.id,
            email: user.email,
            role: user.role,
            accountStatus: user.account_status
        },
        process.env.JWT_SECRET,
        {
            expiresIn: process.env.JWT_EXPIRES_IN || '1d'
        }
    );
}

function formatUserPayload(user) {
    return {
        id: user.id,
        email: user.email,
        role: user.role,
        accountStatus: user.account_status,
        emailVerified: Boolean(user.email_verified)
    };
}

async function register({ email, password, role }) {
    const normalizedEmail = email.trim().toLowerCase();

    const [existingUsers] = await db.execute(
        'SELECT id FROM user_credentials WHERE email = ?',
        [normalizedEmail]
    );

    if (existingUsers.length > 0) {
        throw new Error('Email đã được sử dụng.');
    }

    const passwordHash = await bcrypt.hash(password, 10);

    // CUSTOMER được kích hoạt ngay.
    // CAREGIVER chờ Admin duyệt hồ sơ nhưng vẫn được cấp token hạn chế để hoàn thiện onboarding.
    const accountStatus = role === 'CUSTOMER' ? 'ACTIVE' : 'PENDING';

    const [result] = await db.execute(
        `INSERT INTO user_credentials
        (email, password_hash, role, account_status, email_verified)
        VALUES (?, ?, ?, ?, ?)`,
        [normalizedEmail, passwordHash, role, accountStatus, false]
    );

    const userRecord = {
        id: result.insertId,
        email: normalizedEmail,
        role,
        account_status: accountStatus,
        email_verified: false
    };

    const token = signAccessToken(userRecord);

    return {
        userId: result.insertId,
        email: normalizedEmail,
        role,
        accountStatus,
        user: formatUserPayload(userRecord),
        token,
        accessToken: token
    };
}

async function login({ email, password }) {
    const normalizedEmail = email.trim().toLowerCase();

    const [users] = await db.execute(
        `SELECT id, email, password_hash, role,
                account_status, email_verified
         FROM user_credentials
         WHERE email = ?`,
        [normalizedEmail]
    );

    if (users.length === 0) {
        throw new Error('Email hoặc mật khẩu không chính xác.');
    }

    const user = users[0];

    const isPasswordValid = await bcrypt.compare(
        password,
        user.password_hash
    );

    if (!isPasswordValid) {
        throw new Error('Email hoặc mật khẩu không chính xác.');
    }

    if (user.account_status === 'LOCKED') {
        throw new Error('Tài khoản đã bị khóa.');
    }

    const token = signAccessToken(user);

    await db.execute(
        'UPDATE user_credentials SET last_login_at = NOW() WHERE id = ?',
        [user.id]
    );

    return {
        user: formatUserPayload(user),
        token,
        accessToken: token
    };
}

async function getCurrentUser(userId) {
    const [users] = await db.execute(
        `SELECT id, email, role, account_status, email_verified,
                created_at, last_login_at
         FROM user_credentials
         WHERE id = ?`,
        [userId]
    );

    if (users.length === 0) {
        throw new Error('Không tìm thấy tài khoản.');
    }

    const user = users[0];

    return {
        id: user.id,
        email: user.email,
        role: user.role,
        accountStatus: user.account_status,
        emailVerified: Boolean(user.email_verified),
        createdAt: user.created_at,
        lastLoginAt: user.last_login_at
    };
}

async function getAccountsByRole({ role, status }) {
    const allowedRoles = ['CUSTOMER', 'CAREGIVER', 'ADMIN'];
    const allowedStatuses = ['ACTIVE', 'LOCKED', 'PENDING'];

    const conditions = [];
    const params = [];

    if (role) {
        if (!allowedRoles.includes(role)) {
            throw new Error('Vai trò tài khoản không hợp lệ.');
        }
        conditions.push('role = ?');
        params.push(role);
    }

    if (status && status !== 'ALL') {
        if (!allowedStatuses.includes(status)) {
            throw new Error('Trạng thái tài khoản không hợp lệ.');
        }
        conditions.push('account_status = ?');
        params.push(status);
    }

    const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';

    const [rows] = await db.execute(
        `SELECT id, email, role, account_status, email_verified,
                last_login_at, created_at
         FROM user_credentials
         ${whereClause}
         ORDER BY id DESC`,
        params
    );

    return rows.map((row) => ({
        id: row.id,
        email: row.email,
        role: row.role,
        account_status: row.account_status,
        email_verified: Boolean(row.email_verified),
        last_login_at: row.last_login_at,
        created_at: row.created_at
    }));
}

async function updateAccountStatus(accountId, accountStatus) {
    const allowedStatuses = ['ACTIVE', 'LOCKED', 'PENDING'];
    if (!allowedStatuses.includes(accountStatus)) {
        throw new Error('Trạng thái tài khoản không hợp lệ.');
    }

    const [users] = await db.execute(
        'SELECT id FROM user_credentials WHERE id = ?',
        [accountId]
    );

    if (users.length === 0) {
        throw new Error('Không tìm thấy tài khoản.');
    }

    await db.execute(
        'UPDATE user_credentials SET account_status = ? WHERE id = ?',
        [accountStatus, accountId]
    );

    return {
        id: Number(accountId),
        account_status: accountStatus
    };
}

async function deleteAccount(accountId) {
    const [result] = await db.execute(
        'DELETE FROM user_credentials WHERE id = ?',
        [accountId]
    );

    if (result.affectedRows === 0) {
        throw new Error('Không tìm thấy tài khoản.');
    }
}

module.exports = {
    register,
    login,
    getCurrentUser,
    getAccountsByRole,
    updateAccountStatus,
    deleteAccount
};