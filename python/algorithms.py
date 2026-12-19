"""Размеры в миллиметрах, деньги в копейках."""

from decimal import Decimal

STATUSES = {
    "CREATED": "Создан",
    "APPROVED": "Согласован",
    "PRODUCTION": "В производстве",
    "ASSEMBLY": "На сборке",
    "READY": "Готов",
    "DELIVERED": "Выдан",
}


def check_integer(value, minimum, maximum):
    if type(value) is not int or not minimum <= value <= maximum:
        raise ValueError(f"Ожидается целое число от {minimum} до {maximum}")
    return value


def calculate_panel_area(panel):
    length = check_integer(panel["length"], 1, 100_000)
    width = check_integer(panel["width"], 1, 100_000)
    quantity = check_integer(panel["quantity"], 1, 10_000)
    return Decimal(length * width * quantity) / 1_000_000


def calculate_panel_cost(panel):
    price = check_integer(panel["price_per_m2"], 0, 1_000_000_000)
    cost = calculate_panel_area(panel) * price
    return int(cost.quantize(Decimal("1"), rounding="ROUND_HALF_UP"))


def calculate_fittings_cost(fittings):
    return sum(
        check_integer(item["quantity"], 1, 10_000)
        * check_integer(item["unit_price"], 0, 1_000_000_000)
        for item in fittings
    )


def calculate_order_cost(order):
    areas = {}
    panels = 0
    for panel in order["panels"]:
        material = panel["material"]
        areas[material] = areas.get(material, Decimal(0)) + calculate_panel_area(panel)
        panels += calculate_panel_cost(panel)
    fittings = calculate_fittings_cost(order["fittings"])
    labor = check_integer(order["labor_cost"], 0, 1_000_000_000)
    return {
        "areas": areas,
        "panels": panels,
        "fittings": fittings,
        "labor": labor,
        "total": panels + fittings + labor,
    }


def validate_status_transition(order, target):
    current = order["status"]
    stages = list(STATUSES)
    if current not in stages or target not in stages:
        return False
    if stages.index(target) != stages.index(current) + 1:
        return False
    if target == "APPROVED" and not (order["panels"] or order["fittings"]):
        return False
    return True
