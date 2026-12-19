CREATE TABLE mes_processed (
 message_id VARCHAR(100) PRIMARY KEY,
 kind VARCHAR(12) NOT NULL,
 payload TEXT NOT NULL,
 result VARCHAR(12) NOT NULL
);
CREATE TABLE mes_report (
 order_no VARCHAR(32) PRIMARY KEY REFERENCES mes_order(order_no),
 message_id VARCHAR(100) NOT NULL REFERENCES mes_processed(message_id),
 reported_at TIMESTAMP WITH TIME ZONE NOT NULL
);
