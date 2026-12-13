require('dotenv').config();

const app = require('./app');
const port = Number(process.env.PORT) || 3010;

app.listen(port, () => console.log(`Notification Service đang chạy tại cổng ${port}`));
