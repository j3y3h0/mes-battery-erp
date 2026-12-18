-- 로컬/개발용 역할 계정. 비밀번호는 README에 적는다.
DELETE FROM app_user;

INSERT INTO app_user (username, password_hash, role, active, created_at, updated_at, created_by, updated_by) VALUES
('admin',       '$2a$10$boaGmWjHUpZsxmfjsIEnPeFAaMd6R28U/te6R2maB5M8XVUN2LvsG', 'ADMIN',       TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
('sales',       '$2a$10$BXnySeFXGQrIODra34uh2OlXbnEzWg1aVUFaQCqLZt7/YnVQmK8MW', 'SALES',       TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
('planner',     '$2a$10$zAmkZvO1dbiU1ZrMnreN0.WL2tj887Ybcv1cfOdVGt90flKERmN3e', 'PLANNER',     TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
('warehouse',   '$2a$10$GsCdvT/Vi235i3HRqhbZH.nVSfJLq0yq959ZEWjnqmuQZFQPVMcGS', 'WAREHOUSE',   TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
('integration', '$2a$10$g5beyuNw4/Bf9NhDT01UKe3CflYfXLlt39Ml8aPoPHkeT87JQe9sC', 'INTEGRATION', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');
