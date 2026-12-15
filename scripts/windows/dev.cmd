@echo off
rem ============================================================
rem  Battery ERP - run backend + frontend on Windows (localhost)
rem
rem  usage:
rem    scripts\windows\dev.cmd          backend(local: H2, no DB install) + frontend
rem    scripts\windows\dev.cmd dev      PostgreSQL(docker) + backend(dev) + frontend
rem    scripts\windows\dev.cmd devdb    backend(dev, PostgreSQL already running) + frontend
rem    scripts\windows\dev.cmd mock     frontend only (MSW mock data)
rem ============================================================
setlocal
set "MODE=%~1"
if "%MODE%"=="" set "MODE=local"

if /I "%MODE%"=="mock" (
  start "ERP Frontend (mock)" cmd /k call "%~dp0run-frontend.cmd" mock
  exit /b 0
)

set "PROFILE=%MODE%"
if /I "%MODE%"=="devdb" set "PROFILE=dev"

if /I not "%PROFILE%"=="local" if /I not "%PROFILE%"=="dev" (
  echo [ERROR] unknown mode: %MODE%  ^(local ^| dev ^| devdb ^| mock^)
  exit /b 1
)

if /I "%MODE%"=="dev" (
  call "%~dp0db-up.cmd"
  if errorlevel 1 exit /b 1
)

start "ERP Backend (%PROFILE%)" cmd /k call "%~dp0run-backend.cmd" %PROFILE%
start "ERP Frontend" cmd /k call "%~dp0run-frontend.cmd"

echo.
echo   Backend  : http://localhost:8080/swagger-ui.html
echo   Frontend : http://localhost:5173
echo   (close each window or press Ctrl+C there to stop)
endlocal
