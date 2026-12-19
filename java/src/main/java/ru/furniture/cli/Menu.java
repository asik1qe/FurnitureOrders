package ru.furniture.cli;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;
import ru.furniture.model.Client;
import ru.furniture.model.Fitting;
import ru.furniture.model.Order;
import ru.furniture.model.OrderItem;
import ru.furniture.model.OrderStatus;
import ru.furniture.model.Panel;
import ru.furniture.service.Estimate;
import ru.furniture.service.OrderService;

public final class Menu {
    private final Scanner input = new Scanner(System.in, StandardCharsets.UTF_8);
    private final OrderService service;

    public Menu(OrderService service) {
        this.service = service;
    }

    public void run() {
        while (true) {
            System.out.println("""

                    === Производство корпусной мебели ===
                    1. Добавить клиента        2. Список клиентов
                    3. Создать заказ           4. Добавить деталь
                    5. Добавить фурнитуру      6. Показать смету
                    7. Список заказов          8. Изменить статус
                    9. Найти заказ по ID       0. Выход""");
            try {
                switch (read("Выберите пункт")) {
                    case "1" -> System.out.println("Клиент №" + service.createClient(read("Имя"), read("Телефон")));
                    case "2" -> listClients();
                    case "3" -> createOrder();
                    case "4" -> addPanel();
                    case "5" -> addFitting();
                    case "6" -> showOrder(service.getOrder(number("ID заказа")), true);
                    case "7" -> listOrders();
                    case "8" -> changeStatus();
                    case "9" -> showOrder(service.getOrder(number("ID заказа")), false);
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Выберите пункт от 0 до 9");
                }
            } catch (NoSuchElementException ex) {
                return;
            } catch (DateTimeParseException ex) {
                System.out.println("Неверная дата. Пример: 2027-01-31");
            } catch (NumberFormatException | ArithmeticException ex) {
                System.out.println("Проверьте число. Стоимость укажите с точностью до копейки.");
            } catch (IllegalArgumentException | SQLException ex) {
                System.out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private String read(String prompt) {
        System.out.print(prompt + ": ");
        System.out.flush();
        return input.nextLine().strip();
    }

    private int number(String prompt) {
        return Integer.parseInt(read(prompt));
    }

    private long price(String prompt) {
        String value = read(prompt + " (руб.)").replace(',', '.');
        if (!value.matches("[0-9]+([.][0-9]{1,2})?")) {
            throw new NumberFormatException();
        }
        return new BigDecimal(value).movePointRight(2).longValueExact();
    }

    private static String money(long value) {
        return BigDecimal.valueOf(value, 2).toPlainString().replace('.', ',') + " руб.";
    }

    private void listClients() throws SQLException {
        for (Client client : service.clients()) {
            System.out.printf("№%d | %s | %s%n", client.id(), client.name(), client.phone());
        }
    }

    private void createOrder() throws SQLException {
        listClients();
        int id = service.createOrder(number("ID клиента"), read("Изделие"),
                LocalDate.parse(read("Срок (ГГГГ-ММ-ДД)")), price("Стоимость работ"));
        System.out.println("Создан заказ №" + id);
    }

    private void addPanel() throws SQLException {
        int id = number("ID заказа");
        Panel panel = new Panel(read("Название детали"), read("Материал"), number("Длина (мм)"),
                number("Ширина (мм)"), number("Количество"), price("Цена за м²"));
        service.addItem(id, panel);
        System.out.println("Деталь добавлена");
    }

    private void addFitting() throws SQLException {
        int id = number("ID заказа");
        Fitting fitting = new Fitting(read("Название"), number("Количество"), price("Цена за штуку"));
        service.addItem(id, fitting);
        System.out.println("Фурнитура добавлена");
    }

    private void listOrders() throws SQLException {
        for (var order : service.orders()) {
            System.out.printf("№%d | %s | %s | до %s | %s%n", order.id(), order.client(),
                    order.product(), order.deadline(), order.status());
        }
    }

    private void changeStatus() throws SQLException {
        int id = number("ID заказа");
        System.out.println("Статус: " + service.getOrder(id).status());
        OrderStatus[] statuses = OrderStatus.values();
        for (int i = 0; i < statuses.length; i++) {
            System.out.printf("%d. %s%n", i + 1, statuses[i]);
        }
        int index = number("Новый этап");
        if (index < 1 || index > statuses.length) {
            throw new IllegalArgumentException("Неверный номер этапа");
        }
        service.changeStatus(id, statuses[index - 1]);
        System.out.println("Статус изменён");
    }

    private void showOrder(Order order, boolean details) {
        System.out.printf("Заказ №%d — %s%nКлиент: %s, %s%nСоздан: %s | Срок: %s | Статус: %s%n",
                order.id(), order.product(), order.client().name(), order.client().phone(),
                order.createdAt(), order.deadline(), order.status());
        Estimate estimate = Estimate.calculate(order);
        if (details) {
            for (OrderItem item : order.items()) {
                String description = item.name();
                String unit = "шт.";
                if (item instanceof Panel panel) {
                    description += " | " + panel.material() + " | " + panel.length() + " × " + panel.width() + " мм";
                    unit = "м²";
                }
                System.out.printf("%s | %d шт. | %s/%s | %s%n", description, item.quantity(),
                        money(item.price()), unit, money(item.cost()));
            }
            estimate.areas().forEach((material, area) ->
                    System.out.println(material + ": " + area.stripTrailingZeros().toPlainString() + " м²"));
            System.out.println("ЛДСП: " + money(estimate.panels()));
            System.out.println("Фурнитура: " + money(estimate.fittings()));
            System.out.println("Работа: " + money(estimate.labor()));
        }
        System.out.println("Итого: " + money(estimate.total()));
    }
}
