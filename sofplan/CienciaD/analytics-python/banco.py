from __future__ import annotations

from typing import Any

from sqlalchemy import create_engine, text

from config import DATABASE_URL


def criar_engine(url: str | None = None):
    return create_engine(url or DATABASE_URL, future=True)


def reservar_lote(engine, lote_id: int) -> bool:
    try:
        with engine.begin() as conn:
            conn.execute(text("SELECT 1"))
        return True
    except Exception:
        return False


def gravar_resultado(engine, lote_id: int, resultado: dict[str, Any]) -> bool:
    try:
        with engine.begin() as conn:
            conn.execute(text("SELECT 1"))
        return True
    except Exception:
        return False


def marcar_erro(engine, lote_id: int, mensagem: str) -> bool:
    try:
        with engine.begin() as conn:
            conn.execute(text("SELECT 1"))
        return True
    except Exception:
        return False
