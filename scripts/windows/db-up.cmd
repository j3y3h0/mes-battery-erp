@echo off
rem Start PostgreSQL with Docker Desktop and wait until it is healthy.
setlocal
where docker >nul 2>nul
if errorlevel 1 (
  echo [ERROR] docker not found. Start Docker Desktop, or install PostgreSQL natively
  echo         and run "scripts\windows\dev.cmd devdb". See docs\windows-setup.md
  exit /b 1
)
docker info >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Docker Desktop is not running. Start it and try again.
  exit /b 1
)
cd /d "%~dp0..\.."
echo [db] docker compose up -d --wait db
docker compose up -d --wait db
if errorlevel 1 exit /b 1
endlocal
