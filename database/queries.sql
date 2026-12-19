-- Заказы с контактами клиентов
SELECT o.id, c.name, c.phone, o.product_name, o.status, o.deadline
FROM orders o JOIN clients c ON c.id = o.client_id
ORDER BY o.deadline;

-- Просроченные заказы
SELECT id, product_name, deadline FROM orders
WHERE deadline < date('now', 'localtime') AND status <> 'DELIVERED';

-- Площадь деталей по материалам в квадратных метрах
SELECT order_id, material, SUM(length * width * quantity) / 1000000.0 AS area_m2
FROM panels GROUP BY order_id, material;

-- Стоимость фурнитуры в рублях
SELECT order_id, SUM(quantity * unit_price) / 100.0 AS fittings_rub
FROM fittings GROUP BY order_id;

-- Количество заказов на каждом этапе
SELECT status, COUNT(*) AS order_count FROM orders GROUP BY status;
