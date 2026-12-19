import sqlite3
import sys

from algorithms import STATUSES, calculate_order_cost, validate_status_transition
from database import get_order


def money(value):
    return f"{value // 100},{value % 100:02d} руб."


def main():
    order = get_order(int(input("Номер заказа: ")))
    estimate = calculate_order_cost(order)
    print(f"Заказ №{order['id']} — {order['product_name']}")
    for material, area in estimate["areas"].items():
        print(f"{material}: {area:f} м²")
    print("ЛДСП:", money(estimate["panels"]))
    print("Фурнитура:", money(estimate["fittings"]))
    print("Работа:", money(estimate["labor"]))
    print("Итого:", money(estimate["total"]))
    print("Статус:", STATUSES[order["status"]])
    for number, name in enumerate(STATUSES.values(), 1):
        print(f"{number}. {name}")
    answer = input("Проверить переход к этапу (Enter — выход без проверки): ").strip()
    if answer:
        if not answer.isdecimal() or not 1 <= int(answer) <= len(STATUSES):
            raise ValueError("Неверный номер этапа")
        target = list(STATUSES)[int(answer) - 1]
        allowed = validate_status_transition(order, target)
        print("Переход разрешён" if allowed else "Переход запрещён")
        if order["status"] == "CREATED" and target == "APPROVED" and not allowed:
            print("Для согласования добавьте деталь или фурнитуру в Java.")
        print("Статус в базе не изменён.")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, OverflowError, sqlite3.Error, OSError, EOFError) as error:
        sys.exit(f"Ошибка ввода или чтения заказа: {error}")
