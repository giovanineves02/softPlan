from __future__ import annotations

from typing import Any

from analise import calcular
from banco import criar_engine, gravar_resultado, marcar_erro, reservar_lote
from insights import gerar_insights
from limpeza import tratar


def processar_lote(engine, lote_id: int, linhas: list[dict[str, Any]], recebidas: int) -> dict[str, Any]:
    try:
        reservar_lote(engine, lote_id)
        etapa_limpeza = tratar(linhas)
        resultado = calcular(etapa_limpeza, recebidas)
        resultado["insights"] = gerar_insights(resultado.get("resumo", {}), resultado.get("por_segmento", []), resultado.get("por_servico", []))
        gravar_resultado(engine, lote_id, resultado)
        return resultado
    except Exception as exc:  # pragma: no cover - fallback de segurança
        marcar_erro(engine, lote_id, str(exc))
        raise


if __name__ == "__main__":
    engine = criar_engine()
    exemplo = [
        {
            "codigoCliente": "CTI001",
            "nomeCliente": "Metalúrgica Horizonte",
            "consultor": "ana souza",
            "segmento": "IND.",
            "nivelCliente": "A",
            "faturamentoAnual": 1850000,
            "servicosContratados": "Internet Dedicada;Firewall",
            "dataContratacao": "2025-01-15",
            "cidade": "Campinas",
            "uf": "sp",
        }
    ]
    print(processar_lote(engine, 1, exemplo, 1))
