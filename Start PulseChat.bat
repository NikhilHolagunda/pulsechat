@echo off
title PulseChat
cd /d "%~dp0"
echo Starting PulseChat. The first time takes a few minutes...
docker info >nul 2>&1
if errorlevel 1 (
  echo Docker Desktop is not running. Open Docker Desktop, wait until it says "running", then try again.
  pause
  exit /b 1
)
docker compose up -d --build
if errorlevel 1 (
  echo Something went wrong. Copy the text above and send it to Claude.
  pause
  exit /b 1
)
echo Waiting for the app to be ready...
timeout /t 15 /nobreak >nul
start "" http://localhost:5173
echo PulseChat is running at http://localhost:5173  (close it with "Stop PulseChat.bat")
pause
