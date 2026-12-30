@echo off
setlocal
title Family Guard Backend

if exist "%~dp0backend\package.json" (
    cd /d "%~dp0backend"
) else if exist "%~dp0package.json" (
    cd /d "%~dp0"
) else (
    echo [ERROR] Could not find the backend folder or package.json next to this file.
    echo Keep this .bat file inside D:\Family-Guard-main\Family-Guard-main\ or its backend folder.
    pause
    exit /b 1
)

where node >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Node.js is not installed or not in PATH.
    echo Download it from https://nodejs.org
    pause
    exit /b 1
)

if not exist ".env" (
    if exist ".env.example" (
        echo No .env file found -- creating one from .env.example.
        copy ".env.example" ".env" >nul
    ) else (
        echo [WARNING] No .env or .env.example file found.
    )
)

if not exist "node_modules\dotenv\package.json" (
    echo Installing dependencies, this can take a minute...
    call npm install
    if errorlevel 1 (
        echo.
        echo [ERROR] npm install failed. Check the error above.
        pause
        exit /b 1
    )
)

if not exist "src\server.js" (
    echo [ERROR] Could not find src\server.js inside %cd%
    pause
    exit /b 1
)

echo.
echo Starting the Family Guard backend...
echo Keep this window open while you use the apps. Close it to stop the server.
echo.

node src\server.js

echo.
echo The server stopped.
pause
