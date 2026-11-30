"""Etapa de análise: estatística descritiva do faturamento e contagens por categoria."""

from __future__ import annotations

from typing import Any

import numpy as np
import pandas as pd
from scipy import stats


def resumo_faturamento(series: pd.Series) -> dict[str, float]:
    """Média, mediana, desvio padrão (amostral), mínimo, máximo, amplitude, coeficiente de variação e quartis.

    Valores vazios ou inválidos são ignorados (não contam como zero).
    """
    dados = pd.to_numeric(series, errors="coerce").dropna()
    if dados.empty:
        return {chave: 0.0 for chave in (
            "media", "mediana", "desvio_padrao", "minimo", "maximo", "amplitude",
            "coeficiente_variacao", "quartil_1", "quartil_3", "intervalo_interquartil", "total_faturamento")}

    media = float(dados.mean())
    desvio = float(dados.std(ddof=1)) if len(dados) > 1 else 0.0
    q1 = float(dados.quantile(0.25))
    q3 = float(dados.quantile(0.75))
    return {
        "media": media,
        "mediana": float(dados.median()),
        "desvio_padrao": desvio,
        "minimo": float(dados.min()),
        "maximo": float(dados.max()),
        "amplitude": float(dados.max() - dados.min()),
        # CV = desvio / média, em %. Até ~30%: clientes parecidos; acima: carteira heterogênea.
        "coeficiente_variacao": (desvio / media * 100) if media else 0.0,
        "quartil_1": q1,
        "quartil_3": q3,
        "intervalo_interquartil": q3 - q1,
        "total_faturamento": float(dados.sum()),
    }


def _agrupar(df: pd.DataFrame, coluna: str) -> list[dict[str, Any]]:
    if coluna not in df.columns:
        return []
    valores = df[coluna].replace("", np.nan).dropna()
    return [{coluna: str(chave), "clientes": int(qtd)} for chave, qtd in valores.value_counts().items()]


def _por_servico(df: pd.DataFrame) -> list[dict[str, Any]]:
    todos = [servico for lista in df.get("servicos_contratados", []) if isinstance(lista, list) for servico in lista]
    if not todos:
        return []
    return [{"servico": str(nome), "quantidade": int(qtd)} for nome, qtd in pd.Series(todos).value_counts().items()]


def _por_mes(df: pd.DataFrame) -> list[dict[str, Any]]:
    """Série temporal: quantidade de contratações por mês (evolução de contratações)."""
    if "data_contratacao" not in df.columns:
        return []
    serie = pd.to_datetime(df["data_contratacao"], errors="coerce").dropna()
    if serie.empty:
        return []
    mensal = serie.dt.to_period("M").value_counts().sort_index()
    return [{"mes": str(chave), "quantidade": int(valor)} for chave, valor in mensal.items()]


def _correlacao(df: pd.DataFrame) -> float:
    """Correlação de Pearson entre faturamento anual e quantidade de serviços contratados."""
    if df.empty or "faturamento_anual" not in df.columns:
        return 0.0
    dados = pd.DataFrame({
        "faturamento": pd.to_numeric(df["faturamento_anual"], errors="coerce"),
        "servicos_qtd": df["servicos_contratados"].apply(lambda v: len(v) if isinstance(v, list) else 0),
    }).dropna()
    if dados.shape[0] < 2 or dados["faturamento"].nunique() < 2 or dados["servicos_qtd"].nunique() < 2:
        return 0.0
    corr = np.corrcoef(dados["servicos_qtd"], dados["faturamento"])[0, 1]
    return 0.0 if np.isnan(corr) else float(corr)


def teste_normalidade(series: pd.Series) -> dict[str, Any]:
    """Shapiro-Wilk sobre o faturamento (H0: os dados seguem distribuição normal).

    p-valor < 0,05 -> rejeita H0: não é normal, então a mediana descreve melhor o "cliente típico" que a média.
    Precisa de pelo menos 3 valores diferentes.
    """
    dados = pd.to_numeric(series, errors="coerce").dropna()
    if len(dados) < 3 or dados.nunique() < 3:
        return {"teste": "Shapiro-Wilk", "aplicado": False, "motivo": "São necessários pelo menos 3 valores diferentes."}
    estatistica, p_valor = stats.shapiro(dados)
    return {
        "teste": "Shapiro-Wilk",
        "aplicado": True,
        "estatistica": float(estatistica),
        "p_valor": float(p_valor),
        "normal": bool(p_valor >= 0.05),
    }


def moda(series: pd.Series) -> list[list[Any]]:
    """Os 5 valores mais frequentes, como [valor, quantidade]."""
    valores = series.replace("", np.nan).dropna()
    return [[str(chave), int(qtd)] for chave, qtd in valores.value_counts().head(5).items()]


def calcular(res: dict[str, Any], linhas_recebidas: int) -> dict[str, Any]:
    df = pd.DataFrame(res.get("dados", []))
    descartadas = int(res.get("linhas_descartadas", 0))

    if df.empty:
        return {
            "linhas_recebidas": linhas_recebidas,
            "linhas_validas": 0,
            "linhas_descartadas": descartadas,
            "resumo": {},
            "por_segmento": [],
            "por_nivel": [],
            "por_consultor": [],
            "por_servico": [],
            "por_mes": [],
            "correlacao": 0.0,
            "moda": {"segmento": [], "nivel_cliente": [], "servicos_contratados": []},
            "avisos": res.get("avisos", []),
        }

    df["servicos_contratados"] = df["servicos_contratados"].apply(lambda v: v if isinstance(v, list) else [])

    resumo = {
        "linhas_recebidas": linhas_recebidas,
        "linhas_validas": int(len(df)),
        "linhas_descartadas": descartadas,
        **resumo_faturamento(df["faturamento_anual"]),
    }

    return {
        "linhas_recebidas": linhas_recebidas,
        "linhas_validas": int(len(df)),
        "linhas_descartadas": descartadas,
        "resumo": resumo,
        "por_segmento": _agrupar(df, "segmento"),
        "por_nivel": _agrupar(df, "nivel_cliente"),
        "por_consultor": _agrupar(df, "consultor"),
        "por_servico": _por_servico(df),
        "por_mes": _por_mes(df),
        "correlacao": _correlacao(df),
        "normalidade_faturamento": teste_normalidade(df["faturamento_anual"]),
        "moda": {
            "segmento": moda(df["segmento"]),
            "nivel_cliente": moda(df["nivel_cliente"]),
            "servicos_contratados": moda(pd.Series([s for lista in df["servicos_contratados"] for s in lista], dtype=object)),
        },
        "avisos": res.get("avisos", []),
    }
