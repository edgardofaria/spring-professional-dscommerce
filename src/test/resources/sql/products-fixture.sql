DELETE FROM tb_payment;
DELETE FROM tb_order_item;
DELETE FROM tb_order;
DELETE FROM tb_user_role;
DELETE FROM tb_user;
DELETE FROM tb_role;
DELETE FROM tb_product_category;
DELETE FROM tb_product;
DELETE FROM tb_category;

INSERT INTO tb_category (id, name) VALUES (101, 'Computers');
INSERT INTO tb_product (id, name, description, price, img_url) VALUES
    (101, 'Keyboard', 'Mechanical keyboard for testing', 100.00, 'https://example.com/keyboard.jpg'),
    (102, 'Laptop Air', 'Lightweight laptop for testing', 2000.00, 'https://example.com/air.jpg'),
    (103, 'Laptop Pro', 'Professional laptop for testing', 3000.00, 'https://example.com/pro.jpg'),
    (104, 'Mouse', 'Wireless mouse for testing', 50.00, 'https://example.com/mouse.jpg');
INSERT INTO tb_product_category (product_id, category_id) VALUES
    (101, 101), (102, 101), (103, 101), (104, 101);
INSERT INTO tb_user (id, name, email, birth_date, password, active)
    VALUES (101, 'Test Client', 'fixture@example.com', '1990-01-01', 'unused-test-password', true);
INSERT INTO tb_order (id, moment, status, client_id)
    VALUES (101, '2026-01-01T12:00:00', 0, 101);
INSERT INTO tb_order_item (product_id, order_id, quantity, price) VALUES (103, 101, 1, 3000.00);
