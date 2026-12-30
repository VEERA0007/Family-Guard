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

set "PORT=4000"
set "HOST=0.0.0.0"

netstat -ano | findstr /C:":4000 " | findstr /I "LISTENING" >nul
if not errorlevel 1 (
    echo [WARNING] Something is already listening on port 4000.
    echo Close the other server window first, then double-click this file again.
    pause
    exit /b 1
)

netsh advfirewall firewall show rule name="Family Guard Backend 4000" >nul 2>nul
if errorlevel 1 (
    echo Adding Windows Firewall allow rule for TCP port 4000...
    netsh advfirewall firewall add rule name="Family Guard Backend 4000" dir=in action=allow protocol=TCP localport=4000 profile=any >nul 2>nul
    if errorlevel 1 (
        echo [WARNING] Firewall rule could not be added without admin rights.
        echo Right-click this .bat file and choose "Run as administrator" once if your phone cannot connect.
        echo.
    ) else (
        echo [OK] Firewall rule added for port 4000.
        echo.
    )
)

echo.
echo ======================================================
echo   Family Guard Backend  --  Port 4000  --  No VPN
echo ======================================================
echo   Android Emulator URL : http://10.0.2.2:4000/
node -e "const os=require('os');const n=os.networkInterfaces();const list=[];for(const k of Object.keys(n)){for(const a of (n[k]||[])){if((a.family==='IPv4'||a.family===4)&&a.internal===false&&a.address.startsWith('169.254.')===false){list.push({k,ip:a.address});}}}list.sort((x,y)=>(/wi-?fi|wlan/i.test(x.k)?0:1)-(/wi-?fi|wlan/i.test(y.k)?0:1));if(list.length===0){console.log('  [WARNING] No hotspot/Wi-Fi IPv4 address found. Connect PC first.');}else{for(const x of list){console.log('  Phone hotspot URL    : http://'+x.ip+':'+(process.env.PORT||4000)+'/  ['+x.k+']');}}"
echo ======================================================
echo   Keep this window open while using the app.
echo   Close this window or press Ctrl+C to stop.
echo ======================================================
echo.

node src\server.js

echo.
echo The server stopped.
pause
