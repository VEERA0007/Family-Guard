#!/usr/bin/env bash
# Double-click equivalent for macOS/Linux: on macOS, right-click this file ->
# Open (the first time, to get past Gatekeeper), or run it from a terminal
# with: ./start-server.sh
set -e
cd "$(dirname "$0")/backend"

if [ ! -f ".env" ]; then
    echo "No .env file found -- creating one from .env.example."
    cp .env.example .env
fi

if [ ! -d "node_modules" ]; then
    echo "Installing dependencies for the first time, this can take a minute..."
    npm install
fi

echo ""
echo "Starting the Family Guard backend..."
echo "Keep this window open while you use the apps. Press Ctrl+C to stop the server."
echo ""

node scripts/backup-and-start.js
