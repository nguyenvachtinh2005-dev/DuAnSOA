const express = require('express');
const router = express.Router();

const accountController = require('../controllers/accountController');
const {
    authenticateToken,
    authorizeRoles
} = require('../middleware/authMiddleware');

router.post('/profile', accountController.createProfile);

router.use(authenticateToken);

// ==================== USER PROFILE ====================

router.get(
    '/users/:userId/name',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.getUserNameById
);

router.get(
    '/profile',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.getProfile
);

router.put(
    '/profile',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.updateProfile
);

// ==================== CARE RECIPIENTS ====================

router.get(
    '/recipients',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    accountController.getRecipients
);

router.get(
    '/recipients/:id',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    accountController.getRecipientById
);

router.post(
    '/recipients',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    accountController.createRecipient
);

router.put(
    '/recipients/:id',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    accountController.updateRecipient
);

router.delete(
    '/recipients/:id',
    authorizeRoles('CUSTOMER', 'ADMIN'),
    accountController.deleteRecipient
);

// ==================== USER ADDRESSES ====================

router.get(
    '/addresses',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.getAddresses
);

router.post(
    '/addresses',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.createAddress
);

router.put(
    '/addresses/:id',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.updateAddress
);

router.delete(
    '/addresses/:id',
    authorizeRoles('CUSTOMER', 'CAREGIVER', 'ADMIN'),
    accountController.deleteAddress
);

module.exports = router;