package ru.furniture.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import ru.furniture.model.Client;
import ru.furniture.model.Order;
import ru.furniture.model.OrderItem;
import ru.furniture.model.OrderStatus;
import ru.furniture.repository.OrderRepository;

public final class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    public int createClient(String name, String phone) throws SQLException {
        return repository.insertClient(new Client(0, name, phone));
    }

    public List<Client> clients() throws SQLException {
        return repository.clients();
    }

    public int createOrder(int clientId, String product, LocalDate deadline, long labor) throws SQLException {
        Client client = repository.getClient(clientId);
        Order order = new Order(0, client, product, LocalDate.now(), deadline,
                OrderStatus.CREATED, labor, List.of());
        return repository.insertOrder(order);
    }

    public List<OrderRepository.Summary> orders() throws SQLException {
        return repository.orders();
    }

    public Order getOrder(int id) throws SQLException {
        return repository.getOrder(id);
    }

    public void addItem(int id, OrderItem item) throws SQLException {
        if (!repository.insertItem(id, item)) {
            getOrder(id);
            throw new IllegalArgumentException("После согласования состав заказа менять нельзя");
        }
    }

    public void changeStatus(int id, OrderStatus next) throws SQLException {
        Order order = getOrder(id);
        OrderStatus current = order.status();
        if (!current.canMoveTo(next)) {
            throw new IllegalArgumentException("Переход запрещён. Можно выбрать только следующий этап");
        }
        if (next == OrderStatus.APPROVED && order.items().isEmpty()) {
            throw new IllegalArgumentException(
                    "Переход запрещён. Для согласования добавьте деталь или фурнитуру");
        }
        if (!repository.updateStatus(id, current, next)) {
            throw new IllegalArgumentException("Статус изменился. Откройте заказ повторно");
        }
    }
}
