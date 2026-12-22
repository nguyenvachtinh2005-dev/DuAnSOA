const http = require('http');
const https = require('https');
const { URL } = require('url');

const AUTH_SERVICE_URL = process.env.AUTH_SERVICE_URL || 'http://127.0.0.1:3001';
const ACCOUNT_SERVICE_URL = process.env.ACCOUNT_SERVICE_URL || 'http://127.0.0.1:3002';
const CARE_SERVICE_URL = process.env.CARE_SERVICE_URL || 'http://127.0.0.1:3004';

function forwardRequest(targetBaseUrl, req, res, next) {
    let targetUrl;
    try {
        targetUrl = new URL(req.originalUrl, targetBaseUrl);
    } catch (err) {
        err.status = 502;
        return next(err);
    }

    const client = targetUrl.protocol === 'https:' ? https : http;
    const headers = { ...req.headers };
    headers.host = targetUrl.host;
    delete headers['content-length'];

    const proxyReq = client.request(
        targetUrl,
        {
            method: req.method,
            headers,
            timeout: Number(process.env.REQUEST_TIMEOUT_MS) || 15000
        },
        (proxyRes) => {
            res.status(proxyRes.statusCode || 502);
            Object.entries(proxyRes.headers).forEach(([key, value]) => {
                if (value !== undefined && key.toLowerCase() !== 'transfer-encoding') {
                    res.setHeader(key, value);
                }
            });
            proxyRes.pipe(res);
        }
    );

    proxyReq.on('timeout', () => {
        proxyReq.destroy();
        const err = new Error('Downstream service phản hồi quá thời gian chờ.');
        err.status = 504;
        next(err);
    });

    proxyReq.on('error', (err) => {
        const gatewayErr = new Error(`Không kết nối được downstream service: ${err.message}`);
        gatewayErr.status = 502;
        next(gatewayErr);
    });

    if (req.readable && !req.readableEnded) {
        req.pipe(proxyReq);
    } else if (req.body && Buffer.isBuffer(req.body)) {
        proxyReq.end(req.body);
    } else if (req.body && typeof req.body === 'object' && Object.keys(req.body).length > 0) {
        const payload = JSON.stringify(req.body);
        proxyReq.setHeader('Content-Type', 'application/json');
        proxyReq.setHeader('Content-Length', Buffer.byteLength(payload));
        proxyReq.end(payload);
    } else {
        proxyReq.end();
    }
}

function registerProxyRoutes(app) {
    app.use('/api/auth', (req, res, next) => forwardRequest(AUTH_SERVICE_URL, req, res, next));
    app.use('/api/accounts', (req, res, next) => forwardRequest(ACCOUNT_SERVICE_URL, req, res, next));
    app.use('/api/care', (req, res, next) => forwardRequest(CARE_SERVICE_URL, req, res, next));
}

module.exports = { registerProxyRoutes };