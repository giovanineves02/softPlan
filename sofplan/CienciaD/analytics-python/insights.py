"""Etapa de insights: transforma os números da análise em frases para o dashboard."""

from __future__ import annotations

from typing import Any


def brl(valor: float | None) -> str:
    """1850000.5 -> 'R$ 1.850.000,50'."""
    if valor is None:
        return "R$ 0,00"
    return f"R$ {valor:,.2f}".replace(",", "_").replace(".", ",").replace("_", ".")


def gerar_insights(resumo: dict[str, Any],
                   por_segmento: list[dict[str, Any]] | None = None,
                   por_servico: list[dict[str, Any]] | None = None,
                   por_nivel: list[dict[str, Any]] | None = None) -> list[str]:
    if not resumo:
        return ["Nenhum dado disponível para análise."]

    insights: list[str] = []
    total = int(resumo.get("linhas_validas", 0))

    if por_segmento:
        topo = max(por_segmento, key=lambda item: item.get("clientes", 0))
        pct = topo["clientes"] / total * 100 if total else 0
        insights.append(f"O segmento {topo['segmento']} concentra {topo['clientes']} clientes ({pct:.0f}% da carteira).")

    if por_nivel:
        topo = max(por_nivel, key=lambda item: item.get("clientes", 0))
        insights.append(f"O nível mais comum na carteira é o {topo['nivel_cliente']}, com {topo['clientes']} clientes.")

    if por_servico:
        topo = max(por_servico, key=lambda item: item.get("quantidade", 0))
        insights.append(f"O serviço {topo['servico']} é o mais contratado ({topo['quantidade']} contratações).")

    media = float(resumo.get("media", 0.0))
    mediana = float(resumo.get("mediana", 0.0))
    if media:
        insights.append(f"O faturamento médio é {brl(media)} e a mediana é {brl(mediana)}.")
        if media > mediana * 1.2:
            insights.append("A média está bem acima da mediana: poucos clientes de faturamento alto puxam a média para cima.")
        cv = float(resumo.get("coeficiente_variacao", 0.0))
        perfil = "homogênea (clientes parecidos)" if cv <= 30 else "heterogênea (clientes muito diferentes)"
        insights.append(f"O coeficiente de variação do faturamento é {cv:.0f}%: carteira {perfil}.")

    descartadas = int(resumo.get("linhas_descartadas", 0))
    if descartadas:
        insights.append(f"{descartadas} linha(s) foram descartadas na limpeza (sem código ou código repetido).")

    return insights
