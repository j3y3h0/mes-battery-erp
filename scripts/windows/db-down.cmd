@echo off
rem Stop PostgreSQL container. Data is kept in the docker volume.
rem To delete data too: docker compose down -v
setlocal
cd /d "%~dp0..\.."
docker compose down
endlocal
