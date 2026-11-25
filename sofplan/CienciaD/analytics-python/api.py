from __future__ import annotations

from typing import Any

from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel

from config import ETL_API_KEY, ETL_HOST, ETL_PORT
from main import processar_lote
from banco import criar_engine

app = FastAPI(title="Analytics ETL", version="1.0.0")
engine = criar_engine()


class LotePayload(BaseModel):
    loteId: int
    recebidas: int
    linhas: list[dict[str, Any]]


@app.get("/saude")
def saude() -> dict[str, str]:
    return {"status": "ok"}


def validar_chave(chave: str | None) -> None:
    if chave != ETL_API_KEY:
        raise HTTPException(status_code=401, detail="Chave do ETL inválida.")


@app.post("/testar")
def testar(linhas: list[dict[str, Any]], x_etl_key: str | None = Header(default=None, alias="X-ETL-Key")) -> dict[str, Any]:
    validar_chave(x_etl_key)
    resposta = processar_lote(engine, 0, linhas, len(linhas))
    return {"status": "ok", "resultado": resposta}


@app.post("/etl")
def etl(payload: LotePayload, x_etl_key: str | None = Header(default=None, alias="X-ETL-Key")) -> dict[str, Any]:
    validar_chave(x_etl_key)

    resposta = processar_lote(engine, payload.loteId, payload.linhas, payload.recebidas)
    return {"status": "ok", "resultado": resposta}


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host=ETL_HOST, port=ETL_PORT)
