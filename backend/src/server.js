require('dotenv').config();
const express = require('express');
const cors = require('cors');

const authRoutes = require('./routes/auth');
const parentRoutes = require('./routes/parent');
const deviceRoutes = require('./routes/device');
const { seedDefaultParent } = require('./db/seed');

seedDefaultParent();

const app = express();
app.use(cors());
app.use(express.json());

app.get('/health', (req, res) => res.json({ ok: true, service: 'family-guard-backend' }));

app.use('/api/auth', authRoutes);
app.use('/api/parent', parentRoutes);
app.use('/api/device', deviceRoutes);

app.use((err, req, res, next) => {
  console.error(err);
  res.status(500).json({ error: 'internal_error' });
});

const PORT = process.env.PORT || 4000;
app.listen(PORT, () => console.log(`Family Guard backend listening on :${PORT}`));
