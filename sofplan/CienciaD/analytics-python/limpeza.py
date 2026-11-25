from __future__ import annotations

from typing import Any

import pandas as pd


def limpar_texto(valor: Any) -> str:
    if pd.isna(valor):
        return ""
    return str(valor).strip()


def titulo(valor: Any) -> str:
    texto = limpar_texto(valor)
    if not texto:
        return ""
    return " ".join(palavra.capitalize() for palavra in texto.lower().split())


def padronizar_segmento(valor: Any) -> str:
    texto = limpar_texto(valor).lower()
    mapa = {
        "ind.": "Indústria",
        "industria": "Indústria",
        "com.": "Comércio",
        "comercio": "Comércio",
        "serv.": "Serviços",
        "servicos": "Serviços",
        "publico": "Público",
        "público": "Público",
    }
    return mapa.get(texto, texto.title())


def padronizar_servicos(valor: Any) -> list[str]:
    if pd.isna(valor):
        return []
    if isinstance(valor, list):
        return [str(item).strip() for item in valor if str(item).strip()]
    texto = str(valor).strip()
    if not texto:
        return []
    return [item.strip() for item in texto.split(";") if item.strip()]


def parse_numero(valor: Any, fallback: float = 0.0) -> float:
    if pd.isna(valor):
        return fallback
    texto = str(valor).strip()
    if not texto:
        return fallback
    texto = texto.replace(".", "").replace(" ", "")
    texto = texto.replace("R$", "").replace("%", "")
    texto = texto.replace(".", "").replace(",", ".")
    try:
        return float(texto)
    except ValueError:
        return fallback


def parse_data(valor: Any):
    if pd.isna(valor):
        return pd.NaT
    data = pd.to_datetime(valor, errors="coerce")
    return data


def tratar(bruto: list[dict[str, Any]]) -> dict[str, Any]:
    if not bruto:
        return {"dados": [], "avisos": [], "correcoes": []}

    registros = []
    avisos = []

    for item in bruto:
        if not isinstance(item, dict):
            avisos.append("Registro ignorado por não ser um dicionário.")
            continue

        codigo = limpar_texto(item.get("codigoCliente") or item.get("codigo_cliente")).upper()
        nome = limpar_texto(item.get("nomeCliente") or item.get("nome_cliente"))
        consultor = titulo(item.get("consultor"))
        segmento = padronizar_segmento(item.get("segmento"))
        nivel = limpar_texto(item.get("nivelCliente") or item.get("nivel_cliente")).upper()
        faturamento = parse_numero(item.get("faturamentoAnual") or item.get("faturamento_anual"))
        servicos = padronizar_servicos(item.get("servicosContratados") or item.get("servicos_contratados"))
        data_contratacao = parse_data(item.get("dataContratacao") or item.get("data_contratacao"))
        cidade = limpar_texto(item.get("cidade"))
        uf = limpar_texto(item.get("uf") or item.get("UF")).upper()

        registros.append(
            {
                "codigo_cliente": codigo,
                "nome_cliente": nome,
                "consultor": consultor,
                "segmento": segmento,
                "nivel_cliente": nivel,
                "faturamento_anual": faturamento,
                "servicos_contratados": servicos,
                "data_contratacao": data_contratacao,
                "cidade": cidade,
                "uf": uf,
            }
        )

    df = pd.DataFrame(registros)
    if not df.empty:
        df["data_contratacao"] = pd.to_datetime(df["data_contratacao"], errors="coerce")
        df["faturamento_anual"] = pd.to_numeric(df["faturamento_anual"], errors="coerce").fillna(0.0)
        df["servicos_contratados"] = df["servicos_contratados"].apply(lambda value: value if isinstance(value, list) else [])

    return {"dados": df.to_dict(orient="records"), "avisos": avisos, "correcoes": ["Campos normalizados para snake_case."]}
