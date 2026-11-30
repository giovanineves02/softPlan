"""Orquestra o pipeline de um lote: registrar -> limpar -> analisar -> gerar insights -> gravar."""

from __future__ import annotations

from typing import Any

from analise import calcular
from banco import criar_engine, gravar_resultado, marcar_erro, reservar_lote
from insights import gerar_insights
from limpeza import tratar


def processar_lote(engine, lote_id: int, linhas: list[dict[str, Any]], recebidas: int) -> dict[str, Any]:
    registro_id = None
    try:
        registro_id = reservar_lote(engine, lote_id, recebidas)       # etl_lotes: PROCESSANDO
        etapa_limpeza = tratar(linhas)                                 # limpeza.py
        resultado = calcular(etapa_limpeza, recebidas)                 # analise.py
        resultado["insights"] = gerar_insights(                        # insights.py
            resultado.get("resumo", {}),
            resultado.get("por_segmento", []),
            resultado.get("por_servico", []),
            resultado.get("por_nivel", []),
        )
        gravar_resultado(engine, registro_id, resultado)               # etl_lotes: SUCESSO
        return resultado
    except Exception as exc:
        marcar_erro(engine, registro_id, str(exc))                     # etl_lotes: ERRO
        raise


if __name__ == "__main__":
    # Teste rápido sem a API: python main.py
    import json
    from pathlib import Path

    amostra = json.loads((Path(__file__).parent / "amostras" / "clientes.json").read_text(encoding="utf-8"))
    print(json.dumps(processar_lote(criar_engine(), 1, amostra, len(amostra)), ensure_ascii=False, indent=2, default=str))
