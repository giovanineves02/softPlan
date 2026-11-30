# CTI Insights: Analytics (Python)

Serviço de ciência de dados do CTI Insights. Recebe do Back-End Java os lotes de clientes da planilha e executa quatro etapas:
1. padroniza os textos e valores;
2. descarta o que não pode ser usado;
3. calcula estatística descritiva e um teste de normalidade;
4. gera os insights em texto e grava o resultado no banco.

Visão geral do sistema: [README principal](../../../README.md).

## Stack

| Biblioteca | Uso |
|---|---|
| **FastAPI** | API HTTP e documentação automática (`/docs`, `/redoc`) |
| **Uvicorn** | servidor ASGI que executa a API |
| **Pydantic** | valida o corpo do `POST /etl` (`LotePayload`) |
| **pandas** | tabela de dados, contagens, quartis, série mensal |
| **NumPy** | correlação de Pearson |
| **SciPy** | teste de normalidade Shapiro-Wilk |
| **SQLAlchemy + psycopg** | gravação dos resultados no PostgreSQL (ou SQLite local) |
| **python-dotenv** | leitura do arquivo `.env` |
| **openpyxl** | leitura de `.xlsx` em scripts locais |

## URLs

| Recurso | Produção | Local |
|---|---|---|
| Health check | https://softplan-etl.vercel.app/saude | http://localhost:8000/saude |
| Swagger (testar endpoints) | https://softplan-etl.vercel.app/docs | http://localhost:8000/docs |
| ReDoc (documentação) | https://softplan-etl.vercel.app/redoc | http://localhost:8000/redoc |

### Endpoints

| Método | Rota | Chave `X-ETL-Key`? | Descrição |
|---|---|---|---|
| GET | `/saude` | não | `{"status": "ok"}` se o serviço está no ar |
| POST | `/etl` | sim | processa um lote enviado pelo Back-End: `{loteId, recebidas, linhas}` |
| POST | `/testar` | sim | processa uma lista de linhas enviada manualmente (útil no `/docs`) |
| GET | `/resultados/ultimo` | sim | último lote processado com sucesso (estatísticas e insights) |

Sem a chave correta, a resposta é `401`. A chave é a mesma configurada no Back-End, para que só ele consiga acionar a análise.

## Pipeline de um lote

```mermaid
flowchart TD
    J["Back-End Java<br/>PythonEtlService"] -->|"POST /etl + X-ETL-Key"| A["api.py<br/>valida a chave e o corpo (Pydantic)"]
    A --> M["main.py · processar_lote()"]
    M -->|"1. reservar_lote()"| B1["banco.py<br/>etl_lotes: PROCESSANDO"]
    M -->|"2. tratar()"| L["limpeza.py<br/>padroniza textos, valores e datas<br/>aplica regras de descarte"]
    L -->|"dados limpos + avisos"| AN["analise.py · calcular()<br/>estatística, contagens, série mensal,<br/>correlação, Shapiro-Wilk"]
    AN -->|"resumo e agrupamentos"| I["insights.py · gerar_insights()<br/>frases para o dashboard"]
    I -->|"3. gravar_resultado()"| B2["banco.py<br/>etl_lotes: SUCESSO + JSON"]
    M -.->|"erro em qualquer etapa"| B3["banco.py · marcar_erro()<br/>etl_lotes: ERRO"]
    B2 --> DB[("PostgreSQL")]
    B1 --> DB
    B3 --> DB
```

| Arquivo | Responsabilidade |
|---|---|
| `api.py` | rotas FastAPI, chave de acesso, modelo `LotePayload` |
| `main.py` | orquestra as etapas e registra sucesso ou erro do lote |
| `limpeza.py` | normalização e regras de descarte |
| `analise.py` | estatística descritiva e agrupamentos |
| `insights.py` | transforma números em frases |
| `banco.py` | tabela `etl_lotes` (SQLAlchemy) e leitura do último resultado |
| `config.py` | lê o `.env` (`DATABASE_URL`, `ETL_API_KEY`, `ETL_HOST`, `ETL_PORT`) |
| `amostras/clientes.json` | dados fictícios para teste |

### O que é um lote

Cada planilha importada vira um **lote**. O Back-End gera o `loteId` (timestamp) e envia todas as linhas de uma vez. Cada lote vira uma linha na tabela `etl_lotes`:

| Coluna | Conteúdo |
|---|---|
| `id` | identificador do registro |
| `lote_id` | id enviado pelo Java |
| `status` | `PROCESSANDO` → `SUCESSO` ou `ERRO` |
| `linhas_recebidas` / `linhas_validas` | quantas chegaram e quantas sobraram depois da limpeza |
| `resultado` | JSON completo da análise (estatísticas, agrupamentos, insights, avisos) |
| `mensagem_erro` | motivo da falha, quando houver |
| `criado_em` / `atualizado_em` | datas do processamento |

## Limpeza (`limpeza.py`)

Os nomes de coluna são aceitos em camelCase (`codigoCliente`) ou snake_case (`codigo_cliente`). A saída é sempre em snake_case.

| Regra | Antes | Depois |
|---|---|---|
| Espaços extras | `"  Campinas   SP "` | `"Campinas SP"` |
| Nomes em formato de título | `"ana  SOUZA"` | `"Ana Souza"` |
| Preposições em minúsculas (exceto no início) | `"COMÉRCIO DE PEÇAS DA SILVA"` | `"Comércio de Peças da Silva"` |
| Sinônimos de segmento (comparados sem acento e sem ponto) | `"IND."`, `"Industria"`, `"INDUSTRIAL"` | `"Indústria"` |
| | `"COM."`, `"comercial"` | `"Comércio"` |
| | `"SERV."`, `"servicos"` | `"Serviços"` |
| Serviços: separa, padroniza, unifica sinônimos e remove repetidos | `"link dedicado, BACKUP;backup"` | `["Internet Dedicada", "Backup"]` |
| Valores em reais | `"R$ 1.850.000,00"`, `1850000` | `1850000.0` |
| Datas | `"15/01/2025"`, `"2025-01-15"`, `45672` (número do Excel) | `2025-01-15` |
| Nível | `"a"` | `"A"` |
| UF | `"sp"` | `"SP"` |

As listas de sinônimos ficam no topo de `limpeza.py` (`SINONIMOS_SEGMENTO`, `SINONIMOS_SERVICO`) e podem ser ampliadas sem mexer no resto do código.

### Regras de descarte

| Situação | O que acontece |
|---|---|
| Registro que não é um objeto JSON | **descartado** |
| Sem código do cliente | **descartado** (não dá para identificar o cliente) |
| Código repetido no mesmo lote | **descartado**; fica a primeira ocorrência |
| Nível diferente de A, B ou C | linha mantida, nível vazio e aviso |
| Faturamento inválido (`"abc"`) ou negativo | linha mantida, faturamento vazio (fora das estatísticas) e aviso |
| Data não reconhecida | linha mantida, data vazia e aviso |

Cada descarte ou correção gera um aviso como `"Linha 6: descartada por não ter código do cliente."`, que volta no resultado.

## Análise (`analise.py`)

A estatística é calculada sobre o **faturamento anual**. Valores vazios ou inválidos são ignorados; eles **não** contam como zero, para não puxar a média para baixo.

| Medida | Campo no resultado | Como interpretar |
|---|---|---|
| Média | `media` | faturamento médio da carteira |
| Mediana | `mediana` | o cliente "do meio"; não é afetada por valores extremos |
| Desvio padrão (amostral, `ddof=1`) | `desvio_padrao` | o quanto os valores se afastam da média |
| Mínimo / máximo | `minimo`, `maximo` | menor e maior faturamento |
| Amplitude | `amplitude` | máximo − mínimo |
| Coeficiente de variação | `coeficiente_variacao` | desvio ÷ média × 100. Até ~30%: carteira homogênea; acima: heterogênea |
| Quartis | `quartil_1`, `quartil_3` | 25% e 75% dos clientes faturam até esse valor |
| Intervalo interquartil | `intervalo_interquartil` | Q3 − Q1, a faixa dos 50% centrais |
| Total | `total_faturamento` | soma da carteira |
| Normalidade (Shapiro-Wilk) | `normalidade_faturamento` | p < 0,05 → não é normal: a mediana descreve melhor o cliente típico |
| Correlação de Pearson | `correlacao` | faturamento × quantidade de serviços (−1 a 1) |

Agrupamentos (para os gráficos): `por_segmento`, `por_nivel`, `por_consultor`, `por_servico`, `por_mes` (evolução das contratações) e `moda` (5 valores mais frequentes de segmento, nível e serviço).

Exemplo de `resumo` para um lote com 7 linhas, 2 descartadas:

```json
{ "linhas_recebidas": 7, "linhas_validas": 5, "linhas_descartadas": 2,
  "media": 1637500.12, "mediana": 1585000.0, "desvio_padrao": 621738.36,
  "minimo": 980000.0, "maximo": 2400000.5, "amplitude": 1420000.5,
  "coeficiente_variacao": 37.97, "quartil_1": 1235000.0, "quartil_3": 1987500.12,
  "intervalo_interquartil": 752500.12, "total_faturamento": 6550000.5 }
```

## Insights (`insights.py`)

Frases geradas a partir dos números, por exemplo:

- "O segmento Indústria concentra 2 clientes (40% da carteira)."
- "O serviço Internet Dedicada é o mais contratado (2 contratações)."
- "O faturamento médio é R$ 1.637.500,12 e a mediana é R$ 1.585.000,00."
- "O coeficiente de variação do faturamento é 38%: carteira heterogênea (clientes muito diferentes)."
- "2 linha(s) foram descartadas na limpeza (sem código ou código repetido)."

## Como rodar

```bash
cd sofplan/CienciaD/analytics-python
python -m venv .venv
.venv\Scripts\activate            # Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env            # Linux/macOS: cp .env.example .env
python api.py                     # http://127.0.0.1:8000
```

Para testar o pipeline sem a API (usa `amostras/clientes.json`):

```bash
python main.py
```

### Variáveis de ambiente (`.env`)

| Variável | Padrão | Descrição |
|---|---|---|
| `DATABASE_URL` | `sqlite:///./etl.db` | banco onde a tabela `etl_lotes` é criada. PostgreSQL: `postgresql+psycopg://usuario:senha@host:5432/banco?sslmode=require` |
| `ETL_API_KEY` | `softplan-etl-key` | chave exigida no header `X-ETL-Key`; **troque** e use a mesma no Back-End |
| `ETL_HOST` | `127.0.0.1` | use `0.0.0.0` em servidor/deploy para aceitar conexões externas |
| `ETL_PORT` | `8000` | porta HTTP |

A tabela `etl_lotes` é criada automaticamente na primeira execução.

### Testar pelo Swagger

1. Abra http://localhost:8000/docs.
2. Em `POST /testar`, clique em *Try it out*.
3. Informe a chave em `X-ETL-Key` e cole o conteúdo de `amostras/clientes.json` no corpo.
4. Clique em *Execute*: a resposta traz o `resumo`, os agrupamentos e os `insights`.
