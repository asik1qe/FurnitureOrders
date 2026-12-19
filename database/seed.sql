INSERT INTO clients (id, name, phone) VALUES
    (1, 'Иван Петров', '+7 000 000-00-01'),
    (2, 'Анна Орлова', '+7 000 000-00-02');

INSERT INTO orders (id, client_id, product_name, created_at, deadline, status, labor_cost) VALUES
    (1, 1, 'Боковины тумбы', date('now'), date('now','+7 days'), 'CREATED', 90000),
    (2, 2, 'Стеллаж', date('now','-15 days'), date('now','-1 day'), 'PRODUCTION', 200000);

INSERT INTO panels (order_id, name, material, length, width, quantity, price_per_m2) VALUES
    (1, 'Боковина', 'ЛДСП белая', 800, 500, 2, 150000),
    (2, 'Стойка', 'ЛДСП дуб', 1800, 300, 2, 180000),
    (2, 'Полка', 'ЛДСП дуб', 600, 300, 5, 180000);

INSERT INTO fittings (order_id, name, quantity, unit_price) VALUES
    (1, 'Петля', 4, 10000),
    (2, 'Конфирмат', 20, 800);
