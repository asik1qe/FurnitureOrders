package ru.furniture.model;

import java.time.LocalDate;
import java.util.List;

public record Order(int id, Client client, String product, LocalDate createdAt,
                    LocalDate deadline, OrderStatus status, long laborCost, List<OrderItem> items) {
    public Order {
        if (product.isBlank()) {
            throw new IllegalArgumentException("Укажите название изделия");
        }
        if (deadline.isBefore(createdAt)) {
            throw new IllegalArgumentException("Срок раньше даты создания заказа");
        }
        OrderItem.checkPrice(laborCost);
        items = List.copyOf(items);
    }
}
