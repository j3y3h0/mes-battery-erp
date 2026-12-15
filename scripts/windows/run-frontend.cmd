@echo off
rem usage: run-frontend.cmd [mock]
setlocal
chcp 65001 >nul

where npm >nul 2>nul
if errorlevel 1 (
  echo [ERROR] npm not found. Install Node.js 22 LTS ^(see docs\windows-setup.md^)
  exit /b 1
)

cd /d "%~dp0..\..\frontend"
if not exist node_modules (
  echo [frontend] npm install ...
  call npm install
  if errorlevel 1 exit /b 1
)

if /I "%~1"=="mock" (
  call npm run dev:mock
) else (
  call npm run dev
)
endlocal
