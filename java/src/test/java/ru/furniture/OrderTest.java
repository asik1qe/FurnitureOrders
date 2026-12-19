package ru.furniture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.furniture.database.Database;
import ru.furniture.model.Client;
import ru.furniture.model.Fitting;
import ru.furniture.model.OrderStatus;
import ru.furniture.model.Panel;
import ru.furniture.repository.OrderRepository;
import ru.furniture.service.Estimate;
import ru.furniture.service.OrderService;

class OrderTest {
    @TempDir
    Path directory;

    private void prepare() throws Exception {
        Path source = Path.of("..", "database");
        for (String script : new String[]{"schema.sql", "seed.sql"}) {
            Files.copy(source.resolve(script), directory.resolve(script));
        }
    }

    @Test
    void calculatesPanelAreaAndCost() {
        var panel = new Panel("Полка", "Белая", 800, 500, 2, 150000);
        assertEquals("0.800000", panel.area().toPlainString());
        assertEquals(120000, panel.cost());
    }

    @Test
    void roundsHalfKopeckUp() {
        assertEquals(1, new Panel("Полка", "Дуб", 500, 1000, 1, 1).cost());
        assertEquals(0, new Panel("Полка", "Дуб", 499, 1000, 1, 1).cost());
    }

    @Test
    void checksInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> new Client(0, " ", "000"));
        assertThrows(IllegalArgumentException.class, () -> new Panel("П", "М", 0, 2, 1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Fitting("Петля", -1, 500));
        assertThrows(IllegalArgumentException.class, () -> new Fitting("Петля", 1, -1));
    }

    @Test
    void permitsOnlyNextStage() {
        assertTrue(OrderStatus.CREATED.canMoveTo(OrderStatus.APPROVED));
        assertFalse(OrderStatus.APPROVED.canMoveTo(OrderStatus.CREATED));
        assertFalse(OrderStatus.CREATED.canMoveTo(OrderStatus.ASSEMBLY));
        assertFalse(OrderStatus.DELIVERED.canMoveTo(OrderStatus.DELIVERED));
    }

    @Test
    void calculatesSeedOrders() throws Exception {
        prepare();
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            var first = Estimate.calculate(service.getOrder(1));
            assertEquals(120000, first.panels());
            assertEquals(40000, first.fittings());
            assertEquals(250000, first.total());
            var second = Estimate.calculate(service.getOrder(2));
            assertEquals("1.980000", second.areas().get("ЛДСП дуб").toPlainString());
            assertEquals(572400, second.total());
        }
    }

    @Test
    void checksOrderData() throws Exception {
        prepare();
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            LocalDate today = LocalDate.now();
            assertThrows(IllegalArgumentException.class, () -> service.getOrder(999));
            assertThrows(IllegalArgumentException.class, () -> service.createOrder(777, "Шкаф", today, 0));
            assertThrows(IllegalArgumentException.class, () -> service.createOrder(1, "Стол", today.minusDays(1), 0));
            assertThrows(IllegalArgumentException.class, () -> service.createOrder(1, "Стол", today, -1));
        }
    }

    @Test
    void preservesOrderAndLocksApprovedItems() throws Exception {
        prepare();
        int id;
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            int client = service.createClient("Покупатель", "000");
            id = service.createOrder(client, "Полка", LocalDate.now().plusDays(2), 50000);
            service.addItem(id, new Panel("Полка", "Дуб", 1000, 500, 1, 50000));
            service.addItem(id, new Fitting("Уголок", 2, 2500));
            assertThrows(IllegalArgumentException.class, () -> service.changeStatus(id, OrderStatus.READY));
            service.changeStatus(id, OrderStatus.APPROVED);
            assertThrows(IllegalArgumentException.class, () -> service.addItem(id, new Fitting("Петля", 1, 5)));
        }
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            var order = service.getOrder(id);
            assertEquals(3, service.clients().size());
            assertEquals(3, service.orders().size());
            assertEquals(OrderStatus.APPROVED, order.status());
            assertEquals(80000, Estimate.calculate(order).total());
        }
    }

    @Test
    void rejectsEmptyOrderEvenWithLaborCost() throws Exception {
        prepare();
        int id;
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            id = service.createOrder(1, "Тумба", LocalDate.now(), 90000);
            var error = assertThrows(IllegalArgumentException.class,
                    () -> service.changeStatus(id, OrderStatus.APPROVED));
            assertTrue(error.getMessage().contains("добавьте"));
        }
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            assertEquals(OrderStatus.CREATED, service.getOrder(id).status());
            service.addItem(id, new Fitting("Петля", 1, 200));
            service.changeStatus(id, OrderStatus.APPROVED);
            assertEquals(OrderStatus.APPROVED, service.getOrder(id).status());
        }
    }

    @Test
    void allowsFreePanelButRejectsEmptyZeroCostOrder() throws Exception {
        prepare();
        try (var db = Database.open(directory)) {
            var service = new OrderService(new OrderRepository(db));
            int id = service.createOrder(1, "Полка", LocalDate.now(), 0);
            assertThrows(IllegalArgumentException.class,
                    () -> service.changeStatus(id, OrderStatus.APPROVED));
            assertEquals(OrderStatus.CREATED, service.getOrder(id).status());
            service.addItem(id, new Panel("Полка", "Материал клиента", 600, 300, 1, 0));
            service.changeStatus(id, OrderStatus.APPROVED);
            assertEquals(0, Estimate.calculate(service.getOrder(id)).total());
            assertEquals(OrderStatus.APPROVED, service.getOrder(id).status());
        }
    }
}
