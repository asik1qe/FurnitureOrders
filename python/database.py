"""Чтение заказа из общей базы SQLite."""

import sqlite3
from contextlib import closing
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parents[1] / "database"


def get_order(order_id, directory=DATA_DIR):
    with closing(sqlite3.connect(directory / "furniture.db")) as db:
        db.row_factory = sqlite3.Row
        db.execute("PRAGMA foreign_keys = ON")
        if db.execute("PRAGMA user_version").fetchone()[0] == 0:
            schema = (directory / "schema.sql").read_text(encoding="utf-8")
            seed = (directory / "seed.sql").read_text(encoding="utf-8")
            db.executescript(f"BEGIN;\n{schema}\n{seed}\nCOMMIT;")
        db.execute("BEGIN")
        row = db.execute("SELECT * FROM orders WHERE id = ?", (order_id,)).fetchone()
        if row is None:
            raise ValueError("Заказ не найден")
        order = dict(row)
        for table in ("panels", "fittings"):
            rows = db.execute(f"SELECT * FROM {table} WHERE order_id = ? ORDER BY id", (order_id,))
            order[table] = [dict(item) for item in rows]
        return order
