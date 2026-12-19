from decimal import Decimal
from pathlib import Path
from shutil import copyfile
from subprocess import run

import pytest

from algorithms import (
    calculate_order_cost,
    calculate_panel_area,
    calculate_panel_cost,
    validate_status_transition,
)
from database import DATA_DIR, get_order
from main import money


@pytest.fixture
def directory(tmp_path):
    data = tmp_path / "database"
    data.mkdir()
    for script in ("schema.sql", "seed.sql"):
        copyfile(DATA_DIR / script, data / script)
    return data


def test_seed_estimates(directory):
    estimate = calculate_order_cost(get_order(1, directory))
    assert estimate["areas"]["ЛДСП белая"] == Decimal("0.8")
    assert estimate["panels"] == 120_000
    assert estimate["fittings"] == 40_000
    assert estimate["total"] == 250_000
    second = calculate_order_cost(get_order(2, directory))
    assert second["areas"]["ЛДСП дуб"] == Decimal("1.98")
    assert second["total"] == 572_400


def test_rounding():
    panel = dict(length=500, width=1000, quantity=1, price_per_m2=1)
    assert calculate_panel_cost(panel) == 1
    panel["length"] = 499
    assert calculate_panel_cost(panel) == 0


@pytest.mark.parametrize("field", ["length", "width", "quantity"])
def test_invalid_dimensions(field):
    panel = dict(length=800, width=500, quantity=2)
    panel[field] = 0
    with pytest.raises(ValueError):
        calculate_panel_area(panel)


def test_invalid_price(directory):
    order = get_order(1, directory)
    order["fittings"][0]["unit_price"] = -1
    with pytest.raises(ValueError):
        calculate_order_cost(order)


def test_missing_order(directory):
    with pytest.raises(ValueError, match="Заказ не найден"):
        get_order(999, directory)


def test_transitions(directory):
    order = get_order(1, directory)
    assert validate_status_transition(order, "APPROVED")
    assert not validate_status_transition(order, "PRODUCTION")
    for current, target in [
        ("APPROVED", "CREATED"), ("DELIVERED", "DELIVERED"), ("UNKNOWN", "CREATED")
    ]:
        order["status"] = current
        assert not validate_status_transition(order, target)


@pytest.mark.parametrize("labor_cost", [0, 90000])
def test_empty_order_cannot_be_approved(labor_cost):
    order = dict(status="CREATED", panels=[], fittings=[], labor_cost=labor_cost)
    assert not validate_status_transition(order, "APPROVED")
    assert order["status"] == "CREATED"


@pytest.mark.parametrize("category", ["panels", "fittings"])
def test_free_item_is_enough_for_approval(directory, category):
    sample = get_order(1, directory)
    order = dict(status="CREATED", panels=[], fittings=[], labor_cost=0)
    item = sample[category][0]
    item["price_per_m2" if category == "panels" else "unit_price"] = 0
    order[category].append(item)
    assert calculate_order_cost(order)["total"] == 0
    assert validate_status_transition(order, "APPROVED")


def test_java_and_python_agree(directory):
    jar = Path(__file__).resolve().parents[2] / "java" / "target" / "furniture.jar"
    if not jar.exists():
        pytest.skip("Соберите JAR для сравнения двух реализаций")
    result = run(
        ["java", "-Dstdout.encoding=UTF-8", "-jar", str(jar)],
        cwd=directory.parent,
        input="6\n1\n6\n2\n8\n1\n4\n8\n1\n2\n0\n",
        capture_output=True,
        encoding="utf-8",
        check=True,
        timeout=30,
    )
    for order_id in (1, 2):
        order = get_order(order_id, directory)
        total = calculate_order_cost(order)["total"]
        assert f"Итого: {money(total)}" in result.stdout
    assert "Переход запрещён" in result.stdout
    assert get_order(1, directory)["status"] == "APPROVED"


def test_empty_order_in_both_applications(directory):
    jar = Path(__file__).resolve().parents[2] / "java" / "target" / "furniture.jar"
    if not jar.exists():
        pytest.skip("Соберите JAR для сравнения двух реализаций")
    result = run(
        ["java", "-Dstdout.encoding=UTF-8", "-jar", str(jar)],
        cwd=directory.parent,
        input="3\n1\nShelf\n2099-12-31\n0\n8\n3\n2\n0\n",
        capture_output=True,
        encoding="utf-8",
        check=True,
        timeout=30,
    )
    order = get_order(3, directory)
    assert order["status"] == "CREATED"
    assert "Переход запрещён" in result.stdout
    assert not validate_status_transition(order, "APPROVED")
