CREATE TABLE clients (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    phone TEXT NOT NULL CHECK (length(trim(phone)) > 0)
);

CREATE TABLE orders (
    id INTEGER PRIMARY KEY,
    client_id INTEGER NOT NULL REFERENCES clients(id),
    product_name TEXT NOT NULL CHECK (length(trim(product_name)) > 0),
    created_at TEXT NOT NULL,
    deadline TEXT NOT NULL CHECK (deadline >= created_at),
    status TEXT NOT NULL DEFAULT 'CREATED'
        CHECK (status IN ('CREATED','APPROVED','PRODUCTION','ASSEMBLY','READY','DELIVERED')),
    labor_cost INTEGER NOT NULL CHECK (labor_cost BETWEEN 0 AND 1000000000)
);

CREATE TABLE panels (
    id INTEGER PRIMARY KEY,
    order_id INTEGER NOT NULL REFERENCES orders(id),
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    material TEXT NOT NULL CHECK (length(trim(material)) > 0),
    length INTEGER NOT NULL CHECK (length BETWEEN 1 AND 100000),
    width INTEGER NOT NULL CHECK (width BETWEEN 1 AND 100000),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10000),
    price_per_m2 INTEGER NOT NULL CHECK (price_per_m2 BETWEEN 0 AND 1000000000)
);

CREATE TABLE fittings (
    id INTEGER PRIMARY KEY,
    order_id INTEGER NOT NULL REFERENCES orders(id),
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10000),
    unit_price INTEGER NOT NULL CHECK (unit_price BETWEEN 0 AND 1000000000)
);

CREATE INDEX panels_by_order ON panels(order_id);
CREATE INDEX fittings_by_order ON fittings(order_id);
CREATE INDEX orders_by_client ON orders(client_id);
PRAGMA user_version = 1;
