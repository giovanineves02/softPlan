from __future__ import annotations

from typing import Any

import numpy as np
import pandas as pd
from scipy import stats


def _resumo_serie(series: pd.Series) -> dict[str, float | int]:
    dados = pd.to_numeric(series, errors="coerce").dropna()
    if dados.empty:
        return {
            "media": 0.0,
            "mediana": 0.0,
            "desvio_padrao": 0.0,
            "minimo": 0.0,
            "maximo": 0.0,
            "q1": 0.0,
            "q3": 0.0,
        }

    return {
        "media": float(dados.mean()),
        "mediana": float(dados.median()),
        "desvio_padrao": float(dados.std(ddof=1)) if len(dados) > 1 else 0.0,
        "minimo": float(dados.min()),
        "maximo": float(dados.max()),
        "q1": float(dados.quantile(0.25)),
        "q3": float(dados.quantile(0.75)),
    }


def _agrupar(df: pd.DataFrame, coluna: str) -> list[dict[str, Any]]:
    if coluna not in df.columns:
        return []
    agrupado = df[coluna].dropna().value_counts().reset_index()
    agrupado.columns = [coluna, "clientes"]
    return agrupado.to_dict(orient="records")


def _por_servico(df: pd.DataFrame) -> list[dict[str, Any]]:
    if "servicos_contratados" not in df.columns:
        return []
    todos = []
    for lista in df["servicos_contratados"].dropna():
        if isinstance(lista, list):
            todos.extend(lista)
    if not todos:
        return []
    serie = pd.Series(todos)
    return serie.value_counts().reset_index().rename(columns={"index": "servico", 0: "quantidade"}).to_dict(orient="records")


def _por_mes(df: pd.DataFrame) -> list[dict[str, Any]]:
    if "data_contratacao" not in df.columns:
        return []
    serie = pd.to_datetime(df["data_contratacao"], errors="coerce").dropna()
    if serie.empty:
        return []
    mensal = serie.dt.to_period("M").value_counts().sort_index()
    return [{"mes": str(chave), "quantidade": int(valor)} for chave, valor in mensal.items()]


def _correlacao(df: pd.DataFrame) -> float:
    if df.empty or "faturamento_anual" not in df.columns:
        return 0.0
    faturamento = pd.to_numeric(df["faturamento_anual"], errors="coerce")
    servicos_qtd = df["servicos_contratados"].apply(lambda value: len(value) if isinstance(value, list) else 0)
    dados = pd.DataFrame({"faturamento": faturamento, "servicos_qtd": servicos_qtd}).dropna()
    if dados.shape[0] < 2:
        return 0.0
    corr = np.corrcoef(dados["servicos_qtd"], dados["faturamento"])[0, 1]
    if np.isnan(corr):
        return 0.0
    return float(corr)


def moda(series: pd.Series) -> list[tuple[str, int]]:
    if series.empty:
        return []
    return list(series.dropna().value_counts().head(5).items())


def calcular(res: dict[str, Any], linhas_recebidas: int) -> dict[str, Any]:
    dados = res.get("dados", [])
    df = pd.DataFrame(dados)

    if df.empty:
        return {
            "linhas_recebidas": linhas_recebidas,
            "linhas_validas": 0,
            "resumo": {},
            "por_segmento": [],
            "por_nivel": [],
            "por_consultor": [],
            "por_servico": [],
            "por_mes": [],
            "correlacao": 0.0,
            "moda": {"segmento": [], "nivel_cliente": [], "servicos_contratados": []},
        }

    df["servicos_contratados"] = df["servicos_contratados"].apply(lambda value: value if isinstance(value, list) else [])
    faturamento = pd.to_numeric(df["faturamento_anual"], errors="coerce").fillna(0.0)

    resumo = {
        "linhas_recebidas": linhas_recebidas,
        "linhas_validas": int(len(df)),
        "media": float(faturamento.mean()),
        "mediana": float(faturamento.median()),
        "desvio_padrao": float(faturamento.std(ddof=1)) if len(faturamento) > 1 else 0.0,
        "minimo": float(faturamento.min()),
        "maximo": float(faturamento.max()),
        "total_faturamento": float(faturamento.sum()),
        "quartil_1": float(faturamento.quantile(0.25)),
        "quartil_3": float(faturamento.quantile(0.75)),
    }

    por_segmento = _agrupar(df, "segmento")
    por_nivel = _agrupar(df, "nivel_cliente")
    por_consultor = _agrupar(df, "consultor")
    por_servico = _por_servico(df)
    por_mes = _por_mes(df)
    correlacao = _correlacao(df)

    return {
        "linhas_recebidas": linhas_recebidas,
        "linhas_validas": int(len(df)),
        "resumo": resumo,
        "por_segmento": por_segmento,
        "por_nivel": por_nivel,
        "por_consultor": por_consultor,
        "por_servico": por_servico,
        "por_mes": por_mes,
        "correlacao": correlacao,
        "moda": {
            "segmento": moda(df["segmento"]),
            "nivel_cliente": moda(df["nivel_cliente"]),
            "servicos_contratados": moda(pd.Series([item for lista in df["servicos_contratados"] for item in lista])),
        },
    }
