# --- Build stage: compiles better-sqlite3's native addon -------------------
FROM node:20-bookworm-slim AS builder

RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 make g++ \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev

# --- Runtime stage: no compilers, just the app + built node_modules --------
FROM node:20-bookworm-slim

RUN groupadd -r familyguard && useradd -r -g familyguard familyguard

WORKDIR /app
COPY --from=builder /app/node_modules ./node_modules
COPY package.json ./
COPY src ./src

# SQLite database lives here; mount a volume on this path to persist it
ENV DB_PATH=/app/data/familyguard.db
RUN mkdir -p /app/data && chown -R familyguard:familyguard /app

ENV NODE_ENV=production
ENV PORT=4000
EXPOSE 4000

USER familyguard

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD node -e "require('http').get('http://127.0.0.1:' + (process.env.PORT || 4000) + '/health', r => process.exit(r.statusCode === 200 ? 0 : 1)).on('error', () => process.exit(1))"

CMD ["node", "src/server.js"]
