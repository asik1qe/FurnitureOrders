package ru.furniture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import ru.furniture.cli.Menu;
import ru.furniture.database.Database;
import ru.furniture.repository.OrderRepository;
import ru.furniture.service.OrderService;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Path directory = Path.of("database");
        if (!Files.isDirectory(directory)) {
            directory = Path.of("..", "database");
        }
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            new Menu(service).run();
        } catch (SQLException | IOException ex) {
            System.err.println("Ошибка открытия базы данных: " + ex.getMessage());
            System.exit(1);
        }
    }
}
