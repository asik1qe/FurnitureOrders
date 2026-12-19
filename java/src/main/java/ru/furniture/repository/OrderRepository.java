package ru.furniture.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import ru.furniture.model.Client;
import ru.furniture.model.Fitting;
import ru.furniture.model.Order;
import ru.furniture.model.OrderItem;
import ru.furniture.model.OrderStatus;
import ru.furniture.model.Panel;

public final class OrderRepository {
    private final Connection db;

    public OrderRepository(Connection db) {
        this.db = db;
    }

    private int update(String sql, Object... values) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                query.setObject(i + 1, values[i]);
            }
            return query.executeUpdate();
        }
    }

    private int lastId() throws SQLException {
        try (var query = db.createStatement();
             var row = query.executeQuery("SELECT last_insert_rowid()")) {
            row.next();
            return row.getInt(1);
        }
    }

    public int insertClient(Client client) throws SQLException {
        update("INSERT INTO clients(name, phone) VALUES (?, ?)", client.name(), client.phone());
        return lastId();
    }

    public List<Client> clients() throws SQLException {
        List<Client> clients = new ArrayList<>();
        try (var query = db.createStatement();
             var rows = query.executeQuery("SELECT id, name, phone FROM clients ORDER BY id")) {
            while (rows.next()) {
                clients.add(new Client(rows.getInt("id"), rows.getString("name"), rows.getString("phone")));
            }
        }
        return clients;
    }

    public Client getClient(int id) throws SQLException {
        try (var query = db.prepareStatement("SELECT name, phone FROM clients WHERE id = ?")) {
            query.setInt(1, id);
            try (var row = query.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("Клиент не найден");
                }
                return new Client(id, row.getString("name"), row.getString("phone"));
            }
        }
    }

    public int insertOrder(Order order) throws SQLException {
        update("INSERT INTO orders(client_id, product_name, created_at, deadline, labor_cost)"
                        + " VALUES (?, ?, ?, ?, ?)", order.client().id(), order.product(),
                order.createdAt().toString(), order.deadline().toString(), order.laborCost());
        return lastId();
    }

    public record Summary(int id, String product, String client, String deadline, OrderStatus status) {
    }

    public List<Summary> orders() throws SQLException {
        List<Summary> orders = new ArrayList<>();
        String sql = "SELECT o.id, o.product_name, c.name, o.deadline, o.status"
                + " FROM orders o JOIN clients c ON c.id=o.client_id ORDER BY o.id";
        try (var query = db.createStatement(); var rows = query.executeQuery(sql)) {
            while (rows.next()) {
                orders.add(new Summary(rows.getInt(1), rows.getString(2), rows.getString(3),
                        rows.getString(4), OrderStatus.valueOf(rows.getString(5))));
            }
        }
        return orders;
    }

    public Order getOrder(int id) throws SQLException {
        try (var query = db.prepareStatement("SELECT * FROM orders WHERE id = ?")) {
            query.setInt(1, id);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("Заказ не найден");
                }
                return new Order(id, getClient(row.getInt("client_id")), row.getString("product_name"),
                        LocalDate.parse(row.getString("created_at")), LocalDate.parse(row.getString("deadline")),
                        OrderStatus.valueOf(row.getString("status")), row.getLong("labor_cost"), items(id));
            }
        }
    }

    private List<OrderItem> items(int id) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        try (var query = db.prepareStatement("SELECT * FROM panels WHERE order_id = ? ORDER BY id")) {
            query.setInt(1, id);
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    items.add(new Panel(rows.getString("name"), rows.getString("material"),
                            rows.getInt("length"), rows.getInt("width"), rows.getInt("quantity"),
                            rows.getLong("price_per_m2")));
                }
            }
        }
        try (var query = db.prepareStatement("SELECT * FROM fittings WHERE order_id = ? ORDER BY id")) {
            query.setInt(1, id);
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    items.add(new Fitting(rows.getString("name"), rows.getInt("quantity"),
                            rows.getLong("unit_price")));
                }
            }
        }
        return items;
    }

    public boolean insertItem(int id, OrderItem item) throws SQLException {
        String condition = " FROM orders WHERE id = ? AND status = 'CREATED'";
        if (item instanceof Panel panel) {
            return update("INSERT INTO panels(order_id, name, material, length, width, quantity, price_per_m2)"
                            + " SELECT id, ?, ?, ?, ?, ?, ?" + condition,
                    panel.name(), panel.material(), panel.length(), panel.width(),
                    panel.quantity(), panel.price(), id) == 1;
        }
        return update("INSERT INTO fittings(order_id, name, quantity, unit_price)"
                + " SELECT id, ?, ?, ?" + condition, item.name(), item.quantity(), item.price(), id) == 1;
    }

    public boolean updateStatus(int id, OrderStatus current, OrderStatus next) throws SQLException {
        return update("UPDATE orders SET status=? WHERE id=? AND status=?",
                next.name(), id, current.name()) == 1;
    }
}
