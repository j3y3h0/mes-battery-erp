-- 로컬/개발용 품목. 화성 공장 중심: CELL-P55.
DELETE FROM grade_yield_standard;
DELETE FROM item;

INSERT INTO item (code, name, item_type, unit, safety_stock, lot_managed, mes_managed, active, created_at, updated_at) VALUES
('CELL-P55', '파우치형 NCM 셀 55Ah', 'FINISHED_GOOD', 'EA', 0, FALSE, TRUE, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
