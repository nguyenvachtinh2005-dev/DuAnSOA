const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const multer = require('multer');
const { AppError } = require('./errorMiddleware');

// Lưu tại <service-root>/uploads/caregivers (đồng bộ với process.cwd() khi chạy npm start)
const uploadDir = path.join(process.cwd(), 'uploads', 'caregivers');
fs.mkdirSync(uploadDir, { recursive: true });

const ALLOWED_MIME = new Map([
  ['image/jpeg', '.jpg'],
  ['image/jpg', '.jpg'],
  ['image/png', '.png'],
  ['image/webp', '.webp'],
]);

const storage = multer.diskStorage({
  destination: (req, file, cb) => cb(null, uploadDir),
  filename: (req, file, cb) => {
    const ext = ALLOWED_MIME.get(file.mimetype) || '.jpg';
    const rand = crypto.randomBytes(8).toString('hex');
    cb(null, `cg_${Date.now()}_${rand}${ext}`);
  },
});

const uploadCaregiverImage = multer({
  storage,
  limits: { fileSize: 8 * 1024 * 1024 },
  fileFilter: (req, file, cb) => {
    if (!ALLOWED_MIME.has(file.mimetype)) {
      return cb(new AppError('Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP', 400));
    }
    return cb(null, true);
  },
}).single('file');

module.exports = { uploadCaregiverImage };