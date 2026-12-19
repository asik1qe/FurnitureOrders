package ru.furniture.model;

public record Client(int id, String name, String phone) {
    public Client {
        if (name.isBlank() || phone.isBlank()) {
            throw new IllegalArgumentException("Укажите имя и телефон клиента");
        }
    }
}
