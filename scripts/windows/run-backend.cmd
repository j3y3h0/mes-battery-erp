@echo off
rem usage: run-backend.cmd [local^|dev]   (default: local)
setlocal
chcp 65001 >nul
set "PROFILE=%~1"
if "%PROFILE%"=="" set "PROFILE=local"

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] java not found. Install JDK 21 ^(see docs\windows-setup.md^)
  exit /b 1
)

cd /d "%~dp0..\..\backend"
echo [backend] profile=%PROFILE%
call gradlew.bat bootRun -Pprofile=%PROFILE%
endlocal
