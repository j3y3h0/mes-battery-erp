@echo off
rem Delete the local H2 database (backend\.localdb). Dummy data is reloaded on next start.
rem Stop the backend first.
setlocal
set "LOCALDB=%~dp0..\..\backend\.localdb"
if exist "%LOCALDB%" (
  rmdir /s /q "%LOCALDB%"
  echo [reset] deleted backend\.localdb
) else (
  echo [reset] nothing to delete
)
endlocal
