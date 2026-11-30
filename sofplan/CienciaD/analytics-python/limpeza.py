"""Etapa de limpeza: padroniza os textos e valores da planilha e aplica as regras de descarte."""

from __future__ import annotations

import unicodedata
from typing import Any

import pandas as pd

# Palavras que ficam em minúsculas no meio de nomes ("Comércio De Peças" -> "Comércio de Peças").
PREPOSICOES = {"de", "da", "do", "das", "dos", "e", "em", "na", "no", "para", "com"}

# Sinônimos de segmento. A chave é o texto sem acento, sem ponto e em minúsculas.
SINONIMOS_SEGMENTO = {
    "ind": "Indústria",
    "industria": "Indústria",
    "industrial": "Indústria",
    "com": "Comércio",
    "comercio": "Comércio",
    "comercial": "Comércio",
    "serv": "Serviços",
    "servico": "Serviços",
    "servicos": "Serviços",
    "publico": "Público",
    "setor publico": "Público",
}

# Sinônimos de serviço (mesma regra de chave). Serviços fora da lista só são padronizados no formato.
SINONIMOS_SERVICO = {
    "link dedicado": "Internet Dedicada",
    "internet dedicada": "Internet Dedicada",
    "back up": "Backup",
    "backup": "Backup",
}

NIVEIS_VALIDOS = {"A", "B", "C"}


def limpar_texto(valor: Any) -> str:
    """Remove espaços nas pontas e espaços repetidos no meio."""
    if valor is None or (not isinstance(valor, (list, dict)) and pd.isna(valor)):
        return ""
    return " ".join(str(valor).split())


def chave(valor: Any) -> str:
    """Texto sem acento, sem pontuação e em minúsculas, usado para comparar sinônimos."""
    texto = unicodedata.normalize("NFD", limpar_texto(valor))
    texto = "".join(c for c in texto if unicodedata.category(c) != "Mn").lower()
    texto = texto.replace(".", " ").replace("-", " ").replace("_", " ")
    return " ".join(texto.split())


def titulo(valor: Any) -> str:
    """'ana  SOUZA da silva' -> 'Ana Souza da Silva' (preposições em minúsculas, exceto no início)."""
    palavras = limpar_texto(valor).lower().split()
    return " ".join(
        p if (i > 0 and p in PREPOSICOES) else p.capitalize()
        for i, p in enumerate(palavras)
    )


def padronizar_segmento(valor: Any) -> str:
    """'IND.', 'Industria', 'INDUSTRIA' -> 'Indústria'. Sem sinônimo: só aplica o formato de título."""
    return SINONIMOS_SEGMENTO.get(chave(valor), titulo(valor))


def padronizar_servicos(valor: Any) -> list[str]:
    """'internet dedicada; FIREWALL;firewall' -> ['Internet Dedicada', 'Firewall'] (sem repetir)."""
    if isinstance(valor, list):
        partes = [str(item) for item in valor]
    else:
        texto = limpar_texto(valor)
        for separador in (",", "|"):
            texto = texto.replace(separador, ";")
        partes = texto.split(";")

    servicos: list[str] = []
    for parte in partes:
        if not limpar_texto(parte):
            continue
        nome = SINONIMOS_SERVICO.get(chave(parte), titulo(parte))
        if nome not in servicos:
            servicos.append(nome)
    return servicos


def parse_numero(valor: Any) -> float | None:
    """'R$ 1.850.000,00' -> 1850000.0. Texto inválido ou negativo -> None (fica fora das estatísticas)."""
    if isinstance(valor, bool):
        return None
    if isinstance(valor, (int, float)):
        numero = float(valor)
    else:
        texto = limpar_texto(valor).replace("R$", "").replace(" ", "")
        if not texto:
            return None
        if "," in texto:  # formato brasileiro: ponto = milhar, vírgula = decimal
            texto = texto.replace(".", "").replace(",", ".")
        elif texto.count(".") > 1:  # 1.850.000
            texto = texto.replace(".", "")
        try:
            numero = float(texto)
        except ValueError:
            return None
    if pd.isna(numero) or numero < 0:
        return None
    return numero


def parse_data(valor: Any):
    """Aceita '2025-01-15', '15/01/2025' e o número serial de data do Excel (ex.: 45672)."""
    if valor is None or isinstance(valor, bool):
        return pd.NaT
    if isinstance(valor, (int, float)):
        if pd.isna(valor) or not 0 < valor < 100000:
            return pd.NaT
        return pd.Timestamp("1899-12-30") + pd.Timedelta(days=int(valor))
    texto = limpar_texto(valor)
    if not texto:
        return pd.NaT
    return pd.to_datetime(texto, errors="coerce", dayfirst="/" in texto)


def _campo(item: dict[str, Any], *nomes: str) -> Any:
    """Lê o primeiro nome de coluna que existir (aceita camelCase e snake_case)."""
    for nome in nomes:
        if nome in item and limpar_texto(item[nome]) != "":
            return item[nome]
    return None


def tratar(bruto: list[dict[str, Any]]) -> dict[str, Any]:
    """Limpa o lote e aplica as regras de descarte.

    Descarta a linha quando: não é um objeto; não tem código do cliente; ou repete um código
    que já apareceu no lote (fica a primeira ocorrência).
    Mantém a linha, com aviso, quando: o nível não é A/B/C (nível fica vazio); o faturamento é
    inválido ou negativo (fica sem valor); a data não é reconhecida.
    """
    registros: list[dict[str, Any]] = []
    avisos: list[str] = []
    descartadas = 0
    codigos_vistos: set[str] = set()

    for numero, item in enumerate(bruto or [], start=1):
        if not isinstance(item, dict):
            descartadas += 1
            avisos.append(f"Linha {numero}: descartada por não ser um registro válido.")
            continue

        codigo = limpar_texto(_campo(item, "codigoCliente", "codigo_cliente", "codigo")).upper()
        if not codigo:
            descartadas += 1
            avisos.append(f"Linha {numero}: descartada por não ter código do cliente.")
            continue
        if codigo in codigos_vistos:
            descartadas += 1
            avisos.append(f"Linha {numero}: descartada porque o código {codigo} já apareceu no lote.")
            continue
        codigos_vistos.add(codigo)

        nivel = limpar_texto(_campo(item, "nivelCliente", "nivel_cliente", "nivel")).upper()
        if nivel not in NIVEIS_VALIDOS:
            if nivel:
                avisos.append(f"Linha {numero}: nível '{nivel}' não é A, B ou C e ficou vazio.")
            nivel = ""

        faturamento_bruto = _campo(item, "faturamentoAnual", "faturamento_anual")
        faturamento = parse_numero(faturamento_bruto)
        if faturamento_bruto is not None and faturamento is None:
            avisos.append(f"Linha {numero}: faturamento '{faturamento_bruto}' inválido; ficou fora das estatísticas.")

        data_bruta = _campo(item, "dataContratacao", "data_contratacao")
        data_contratacao = parse_data(data_bruta)
        if data_bruta is not None and pd.isna(data_contratacao):
            avisos.append(f"Linha {numero}: data '{data_bruta}' não reconhecida.")

        registros.append(
            {
                "codigo_cliente": codigo,
                "nome_cliente": titulo(_campo(item, "nomeCliente", "nome_cliente")),
                "consultor": titulo(_campo(item, "consultor")),
                "segmento": padronizar_segmento(_campo(item, "segmento")),
                "nivel_cliente": nivel,
                "faturamento_anual": faturamento,
                "servicos_contratados": padronizar_servicos(_campo(item, "servicosContratados", "servicos_contratados")),
                "data_contratacao": data_contratacao,
                "cidade": titulo(_campo(item, "cidade")),
                "uf": limpar_texto(_campo(item, "uf", "UF")).upper(),
            }
        )

    return {
        "dados": registros,
        "avisos": avisos,
        "linhas_descartadas": descartadas,
        "correcoes": ["Campos convertidos para snake_case, textos padronizados e sinônimos unificados."],
    }
