package ru.furniture.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Panel extends OrderItem {
    private final String material;
    private final int length;
    private final int width;

    public Panel(String name, String material, int length, int width, int quantity, long price) {
        super(name, quantity, price);
        if (material.isBlank()) {
            throw new IllegalArgumentException("Укажите материал");
        }
        if (length < 1 || width < 1 || length > 100_000 || width > 100_000) {
            throw new IllegalArgumentException("Размеры должны быть от 1 до 100 000 мм");
        }
        this.material = material;
        this.length = length;
        this.width = width;
    }

    public BigDecimal area() {
        return BigDecimal.valueOf((long) length * width * quantity(), 6);
    }

    @Override
    public long cost() {
        return area().multiply(BigDecimal.valueOf(price()))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public String material() {
        return material;
    }

    public int length() {
        return length;
    }

    public int width() {
        return width;
    }
}
