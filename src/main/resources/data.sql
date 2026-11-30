INSERT INTO users (username, password_hash, salt, role)
VALUES ('demo', 'MgqFV4qNA5s3Lt2cLrc8OJuPL8CyFWkYd/A4Cz1ULxY=', 'ZmluYW5jZS1kZW1vLXNsdA==', 'USER');

INSERT INTO categories (user_id, name, type) SELECT id, 'Зарплата', 'INCOME' FROM users WHERE username = 'demo';
INSERT INTO categories (user_id, name, type) SELECT id, 'Продукты', 'EXPENSE' FROM users WHERE username = 'demo';
INSERT INTO categories (user_id, name, type) SELECT id, 'Транспорт', 'EXPENSE' FROM users WHERE username = 'demo';
INSERT INTO categories (user_id, name, type) SELECT id, 'Жильё', 'EXPENSE' FROM users WHERE username = 'demo';
INSERT INTO categories (user_id, name, type) SELECT id, 'Развлечения', 'EXPENSE' FROM users WHERE username = 'demo';

INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 2500.00, 'Зарплата за октябрь', DATE '2026-10-05', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Зарплата';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 320.40, 'Супермаркет', DATE '2026-10-08', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Продукты';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 410.00, 'Коммунальные платежи', DATE '2026-10-15', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Жильё';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 60.00, 'Кино', DATE '2026-10-20', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Развлечения';

INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 2600.00, 'Зарплата за ноябрь', DATE '2026-11-05', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Зарплата';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 275.30, 'Супермаркет', DATE '2026-11-07', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Продукты';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 45.00, 'Проездной', DATE '2026-11-10', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Транспорт';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 98.60, 'Рынок', DATE '2026-11-14', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Продукты';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 410.00, 'Коммунальные платежи', DATE '2026-11-15', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Жильё';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 120.00, 'Концерт', DATE '2026-11-18', 'COMPLETED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Развлечения';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 500.00, 'Отменённая покупка', DATE '2026-11-12', 'CANCELLED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Продукты';
INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status)
SELECT c.user_id, c.id, 80.00, 'Билеты в театр', DATE '2026-12-20', 'PLANNED'
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Развлечения';

INSERT INTO budgets (user_id, category_id, month_start, limit_amount)
SELECT c.user_id, c.id, DATE '2026-11-01', 600.00
FROM categories c JOIN users u ON u.id = c.user_id WHERE u.username = 'demo' AND c.name = 'Продукты';