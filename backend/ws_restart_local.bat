@echo off
echo === Restarting Local WebSocket Server ===
echo.

echo Stopping existing WebSocket server process...
wmic process where "name='php.exe' and commandline like '%%server.php%%'" call terminate >nul 2>&1
timeout /t 2 /nobreak >nul

echo Starting WebSocket server...
start "WebSocket Server" /MIN php "%~dp0ws-server\server.php"

timeout /t 2 /nobreak >nul
echo.
echo WebSocket server started on ws://localhost:8081
echo Keep this window open — closing it stops the server.
echo.
pause
