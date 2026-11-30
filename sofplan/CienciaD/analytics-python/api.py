"""API FastAPI do serviço de análise. Documentação automática em /docs (Swagger) e /redoc."""

from __future__ import annotations

from typing import Any

from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field

from banco import criar_engine, ultimo_resultado
from config import ETL_API_KEY, ETL_HOST, ETL_PORT
from main import processar_lote

app = FastAPI(
    title="CTI Insights - Analytics",
    version="1.1.0",
    description="Recebe lotes de clientes do backend Java, padroniza os dados, calcula estatísticas e gera insights.",
)
engine = criar_engine()


class LotePayload(BaseModel):
    """Corpo enviado pelo backend Java (PythonEtlService)."""

    loteId: int = Field(description="Identificador do lote (timestamp gerado pelo Java)")
    recebidas: int = Field(ge=0, description="Quantidade de linhas enviadas")
    linhas: list[dict[str, Any]] = Field(description="Linhas da planilha, uma por cliente")


def validar_chave(chave: str | None) -> None:
    if chave != ETL_API_KEY:
        raise HTTPException(status_code=401, detail="Chave do ETL inválida.")


@app.get("/saude", tags=["Saúde"])
def saude() -> dict[str, str]:
    """Health check: responde {"status": "ok"} se o serviço está no ar."""
    return {"status": "ok"}


@app.post("/etl", tags=["ETL"])
def etl(payload: LotePayload, x_etl_key: str | None = Header(default=None, alias="X-ETL-Key")) -> dict[str, Any]:
    """Processa um lote enviado pelo backend. Exige o header X-ETL-Key."""
    validar_chave(x_etl_key)
    resposta = processar_lote(engine, payload.loteId, payload.linhas, payload.recebidas)
    return {"status": "ok", "resultado": resposta}


@app.post("/testar", tags=["ETL"])
def testar(linhas: list[dict[str, Any]], x_etl_key: str | None = Header(default=None, alias="X-ETL-Key")) -> dict[str, Any]:
    """Processa uma lista de linhas enviada manualmente (para testes no /docs). Exige X-ETL-Key."""
    validar_chave(x_etl_key)
    resposta = processar_lote(engine, 0, linhas, len(linhas))
    return {"status": "ok", "resultado": resposta}


@app.get("/resultados/ultimo", tags=["Resultados"])
def resultado_mais_recente(x_etl_key: str | None = Header(default=None, alias="X-ETL-Key")) -> dict[str, Any]:
    """Último lote processado com sucesso (estatísticas e insights). Exige X-ETL-Key."""
    validar_chave(x_etl_key)
    resultado = ultimo_resultado(engine)
    if resultado is None:
        raise HTTPException(status_code=404, detail="Nenhum lote processado ainda.")
    return resultado


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host=ETL_HOST, port=ETL_PORT)
