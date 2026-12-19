package ru.furniture.model;

public final class Fitting extends OrderItem {
    public Fitting(String name, int quantity, long price) {
        super(name, quantity, price);
    }

    @Override
    public long cost() {
        return quantity() * price();
    }
}
