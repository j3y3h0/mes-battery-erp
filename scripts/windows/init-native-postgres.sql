-- Windows에 PostgreSQL을 직접 설치한 경우 1회 실행
--   psql -U postgres -f scripts\windows\init-native-postgres.sql
-- (pgAdmin Query Tool에 붙여넣어 실행해도 된다)
CREATE ROLE erp WITH LOGIN PASSWORD 'erp';
CREATE DATABASE erp OWNER erp ENCODING 'UTF8' TEMPLATE template0;
