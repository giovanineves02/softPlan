from __future__ import annotations

from typing import Any


def brl(valor: float) -> str:
    if valor is None:
        return "R$ 0,00"
    return f"R$ {valor:,.2f}".replace(",", "_").replace(".", ",").replace("_", ".")


def _virg(valor: Any) -> str:
    return str(valor).replace(".", ",")


def gerar_insights(resumo: dict[str, Any], por_segmento: list[dict[str, Any]] | None = None, por_servico: list[dict[str, Any]] | None = None) -> list[str]:
    insights: list[str] = []

    if not resumo:
        return ["Nenhum dado disponível para análise."]

    segmento_top = None
    if por_segmento:
        segmento_top = max(por_segmento, key=lambda item: item.get("clientes", 0))

    servico_top = None
    if por_servico:
        servico_top = max(por_servico, key=lambda item: item.get("quantidade", 0))

    total = int(resumo.get("linhas_validas", 0))
    media = float(resumo.get("media", 0.0))
    mediana = float(resumo.get("mediana", 0.0))

    if segmento_top:
        nome = segmento_top.get("segmento", "segmento")
        qtd = segmento_top.get("clientes", 0)
        pct = (qtd / total * 100) if total else 0
        insights.append(f"O segmento {nome} concentra {qtd} clientes, representando {pct:.0f}% do total.")

    if servico_top:
        nome = servico_top.get("servico", "serviço")
        qtd = servico_top.get("quantidade", 0)
        insights.append(f"O serviço {nome} aparece {qtd} vezes, liderando a demanda de contratações.")

    insights.append(f"O faturamento médio foi de {brl(media)}, enquanto a mediana ficou em {brl(mediana)}.")
    return insights
