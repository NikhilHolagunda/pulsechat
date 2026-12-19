@echo off
cd /d "%~dp0"
docker compose down
echo PulseChat is stopped. Your messages are kept for next time.
pause
