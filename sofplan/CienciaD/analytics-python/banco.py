"""Persistência dos resultados de análise (tabela etl_lotes), via SQLAlchemy.

Funciona com PostgreSQL (DATABASE_URL=postgresql+psycopg://...) e com SQLite (padrão local).
"""

from __future__ import annotations

import json
from datetime import datetime, timezone
from typing import Any

from sqlalchemy import (BigInteger, Column, DateTime, Integer, MetaData, String, Table, Text,
                        create_engine, insert, select, update)

from config import DATABASE_URL

metadata = MetaData()

etl_lotes = Table(
    "etl_lotes",
    metadata,
    Column("id", Integer, primary_key=True, autoincrement=True),
    Column("lote_id", BigInteger, nullable=False),          # id enviado pelo backend Java
    Column("status", String(20), nullable=False),           # PROCESSANDO, SUCESSO ou ERRO
    Column("linhas_recebidas", Integer, nullable=False, default=0),
    Column("linhas_validas", Integer),
    Column("resultado", Text),                              # JSON com estatísticas e insights
    Column("mensagem_erro", Text),
    Column("criado_em", DateTime(timezone=True), nullable=False),
    Column("atualizado_em", DateTime(timezone=True)),
)


def _agora() -> datetime:
    return datetime.now(timezone.utc)


def criar_engine(url: str | None = None):
    """Cria a conexão e garante que a tabela etl_lotes existe."""
    engine = create_engine(url or DATABASE_URL, future=True, pool_pre_ping=True)
    metadata.create_all(engine)
    return engine


def reservar_lote(engine, lote_id: int, recebidas: int) -> int:
    """Registra o lote como PROCESSANDO e devolve o id do registro."""
    with engine.begin() as conn:
        resultado = conn.execute(
            insert(etl_lotes).values(lote_id=lote_id, status="PROCESSANDO", linhas_recebidas=recebidas, criado_em=_agora())
        )
        return int(resultado.inserted_primary_key[0])


def gravar_resultado(engine, registro_id: int, resultado: dict[str, Any]) -> None:
    with engine.begin() as conn:
        conn.execute(
            update(etl_lotes)
            .where(etl_lotes.c.id == registro_id)
            .values(status="SUCESSO",
                    linhas_validas=int(resultado.get("linhas_validas", 0)),
                    resultado=json.dumps(resultado, ensure_ascii=False, default=str),
                    atualizado_em=_agora())
        )


def marcar_erro(engine, registro_id: int | None, mensagem: str) -> None:
    if registro_id is None:
        return
    with engine.begin() as conn:
        conn.execute(
            update(etl_lotes)
            .where(etl_lotes.c.id == registro_id)
            .values(status="ERRO", mensagem_erro=mensagem[:2000], atualizado_em=_agora())
        )


def ultimo_resultado(engine) -> dict[str, Any] | None:
    """Último lote processado com sucesso (usado por GET /resultados/ultimo)."""
    with engine.connect() as conn:
        linha = conn.execute(
            select(etl_lotes).where(etl_lotes.c.status == "SUCESSO").order_by(etl_lotes.c.id.desc()).limit(1)
        ).mappings().first()
    if linha is None:
        return None
    return {
        "loteId": linha["lote_id"],
        "processadoEm": linha["atualizado_em"].isoformat() if linha["atualizado_em"] else None,
        "resultado": json.loads(linha["resultado"]) if linha["resultado"] else None,
    }
