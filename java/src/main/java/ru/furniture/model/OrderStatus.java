package ru.furniture.model;

public enum OrderStatus {
    CREATED("Создан"),
    APPROVED("Согласован"),
    PRODUCTION("В производстве"),
    ASSEMBLY("На сборке"),
    READY("Готов"),
    DELIVERED("Выдан");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public boolean canMoveTo(OrderStatus next) {
        return next != null && next.ordinal() == ordinal() + 1;
    }

    @Override
    public String toString() {
        return label;
    }
}
