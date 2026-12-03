
const express = require('express');
const router = express.Router();

const authController = require('../controllers/authController');
const { authenticateToken } = require('../middleware/authMiddleware');

router.post('/register', authController.register);
router.post('/login', authController.login);
router.get('/me', authenticateToken, authController.getMe);
router.get('/admin/accounts', authenticateToken, authController.getAdminAccounts);
router.patch('/admin/accounts/:id/status', authenticateToken, authController.updateAdminAccountStatus);
router.delete('/admin/accounts/:id', authenticateToken, authController.deleteAdminAccount);

module.exports = router;
