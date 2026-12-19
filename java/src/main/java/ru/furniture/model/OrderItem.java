package ru.furniture.model;

public abstract class OrderItem implements Priced {
    private final String name;
    private final int quantity;
    private final long price;

    protected OrderItem(String name, int quantity, long price) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("Название позиции обязательно");
        }
        if (quantity < 1 || quantity > 10_000) {
            throw new IllegalArgumentException("Количество должно быть от 1 до 10 000");
        }
        checkPrice(price);
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    public static void checkPrice(long value) {
        if (value < 0 || value > 1_000_000_000L) {
            throw new IllegalArgumentException("Цена должна быть от 0 до 10 000 000 руб.");
        }
    }

    public String name() {
        return name;
    }

    public int quantity() {
        return quantity;
    }

    public long price() {
        return price;
    }
}
