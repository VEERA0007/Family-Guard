@echo off
setlocal
title Family Guard Backend

cd /d "%~dp0backend"

if not exist ".env" (
    echo No .env file found -- creating one from .env.example.
    copy ".env.example" ".env" >nul
)

if not exist "node_modules" (
    echo Installing dependencies for the first time, this can take a minute...
    call npm install
    if errorlevel 1 (
        echo.
        echo npm install failed. Is Node.js installed? https://nodejs.org
        pause
        exit /b 1
    )
)

echo.
echo Starting the Family Guard backend...
echo Keep this window open while you use the apps. Close it to stop the server.
echo.

node scripts\backup-and-start.js

echo.
echo The server stopped.
pause
