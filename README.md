# CTI Insights (SOFTPLAN)

Sistema web que recebe a planilha de clientes da **Provedor CTI**, padroniza os dados, grava no banco e mostra dashboards com indicadores e insights comerciais (por segmento, nível A/B/C, faturamento e serviços).

Projeto Integrador II do curso de Análise e Desenvolvimento de Sistemas do SENAI "Roberto Mange".

**Problema:** a CTI mantém a carteira de clientes em planilhas Excel preenchidas à mão. A mesma informação aparece escrita de formas diferentes ("IND.", "Industria", "INDUSTRIA"), há campos em branco, e não existe nenhuma análise da carteira.

**Solução:** o usuário envia a planilha por um site. O sistema valida e trata os dados, grava tudo no PostgreSQL, calcula estatísticas em Python e exibe os resultados em gráficos.

## Estrutura do repositório

```
softPlan/
├── README.md                      ← este arquivo (visão geral)
└── sofplan/
    ├── FrontEnd/                  ← interface web (Vue 3)                  → FrontEnd/README.md
    ├── BackEnd/                   ← API REST (Java / Spring Boot)          → BackEnd/README.md
    └── CienciaD/
        └── analytics-python/      ← serviço de análise (Python / FastAPI)  → analytics-python/README.md
```

| Pasta | Camada | Papel |
|---|---|---|
| [`sofplan/FrontEnd/`](sofplan/FrontEnd/README.md) | Apresentação | Login, leitura e pré-validação da planilha no navegador, envio para a API, dashboards, relatório em PDF e cadastros (clientes e consultores). **Não acessa o banco.** |
| [`sofplan/BackEnd/`](sofplan/BackEnd/README.md) | Aplicação | Autenticação JWT, autorização, validação no servidor, CRUD, gravação dos clientes/serviços/contratos importados e chamada ao serviço Python. |
| [`sofplan/CienciaD/analytics-python/`](sofplan/CienciaD/analytics-python/README.md) | Análise de dados | Limpeza e padronização (pandas), estatística descritiva, geração de insights e gravação do resultado de cada lote. |

## Arquitetura

```mermaid
flowchart LR
    U([Usuário da CTI]) -->|navegador| FE["Front-End<br/>Vue 3 + Vite<br/>(Vercel)"]
    FE -->|"HTTPS · JSON<br/>Authorization: Bearer JWT"| BE["Back-End<br/>Spring Boot<br/>:8080"]
    BE -->|"HTTP · JSON<br/>X-ETL-Key"| PY["Analytics<br/>FastAPI<br/>:8000"]
    BE -->|"JDBC (SSL)<br/>usuarios, consultores, clientes,<br/>servicos, contratos, telemetrias"| DB[("PostgreSQL<br/>Azure Database<br/>for PostgreSQL")]
    PY -->|"SQLAlchemy + psycopg<br/>etl_lotes"| DB
```

- O **front-end só fala com o back-end.** Ele nunca acessa o banco nem o Python diretamente.
- O **back-end** é a única porta de entrada. Ele exige o token JWT em todas as rotas, exceto login e troca de senha, e chama o Python com uma chave compartilhada (`X-ETL-Key`).
- **Banco de dados:** os dois serviços usam o mesmo PostgreSQL. O Java grava os dados operacionais (contas, consultores, clientes, serviços, contratos e telemetria) e o Python grava o resultado das análises (tabela `etl_lotes`).

### Fluxo de uma importação

```mermaid
sequenceDiagram
    actor U as Usuário
    participant FE as Front-End
    participant BE as Back-End
    participant PY as Analytics (Python)
    participant DB as PostgreSQL

    U->>FE: escolhe a planilha (.xlsx/.xls/.csv)
    FE->>FE: lê o arquivo (SheetJS), aponta erros e padroniza textos
    FE->>BE: POST /api/importacao (JWT)
    BE->>BE: valida colunas obrigatórias e cada linha
    BE->>DB: grava clientes, serviços, contratos e telemetria
    BE->>PY: POST /etl (X-ETL-Key)
    PY->>PY: limpeza → análise → insights
    PY->>DB: grava o resultado em etl_lotes
    PY-->>BE: estatísticas e insights
    BE-->>FE: resumo da importação (criados, atualizados, avisos)
    FE-->>U: dashboard e relatório
```

## URLs

| Serviço | Produção | Local |
|---|---|---|
| Front-End | https://softplan.vercel.app | http://localhost:5173 |
| Back-End | https://softplan-api.onrender.com | http://localhost:8080 |
| Analytics (health check) | https://softplan-etl.vercel.app/saude | http://localhost:8000/saude |
| Analytics (documentação) | https://softplan-etl.vercel.app/docs e https://softplan-etl.vercel.app/redoc | http://localhost:8000/docs e http://localhost:8000/redoc |

> A API está no plano gratuito do Render, que desliga o serviço após alguns minutos sem uso. A primeira requisição depois disso pode levar cerca de 1 minuto. As rotas da API exigem login, então abrir a URL direto no navegador retorna 401: isso indica que ela está no ar.

## Como rodar localmente

Pré-requisitos: **Git**, **Node.js 20+**, **JDK 17+**, **Python 3.11+** e acesso a um **PostgreSQL**. O projeto usa o Azure Database for PostgreSQL; para o Python, também dá para usar SQLite localmente.

Suba os serviços **nesta ordem**: cada camada depende da anterior.

```bash
git clone https://github.com/giovanineves02/softPlan.git
cd softPlan/sofplan
```

**1. Banco de dados.** Crie o banco PostgreSQL e libere o seu IP no firewall. No Azure: *Networking → Add current client IP address*. As tabelas são criadas automaticamente pelo Hibernate (Java) e pelo SQLAlchemy (Python) na primeira execução.

**2. Analytics (Python)**, porta 8000:

```bash
cd CienciaD/analytics-python
python -m venv .venv
.venv\Scripts\activate          # Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env          # Linux/macOS: cp .env.example .env  → preencha DATABASE_URL e ETL_API_KEY
python api.py
```

**3. Back-End (Java)**, porta 8080. Em outro terminal, a partir de `sofplan/`:

```bash
cd BackEnd
copy .env.example .env          # preencha DB_*, JWT_SECRET e ETL_API_KEY (a mesma do Python)
mvnw.cmd spring-boot:run        # Linux/macOS: ./mvnw spring-boot:run
```

**4. Front-End**, porta 5173. Em outro terminal, a partir de `sofplan/`:

```bash
cd FrontEnd
npm install
npm run dev
```

Abra http://localhost:5173. Em desenvolvimento, o Vite repassa as chamadas `/api` para `localhost:8080`.

**5. Primeiro acesso.** Não existe cadastro público de contas. A primeira conta é criada direto no banco, com a senha em hash BCrypt. O passo a passo está em [BackEnd/README.md → Primeiro usuário](sofplan/BackEnd/README.md#primeiro-usuário).

## Tecnologias

| Camada | Principais tecnologias |
|---|---|
| Front-End | Vue 3 (Composition API), Vite, Vue Router, Pinia, Tailwind CSS, Chart.js, SheetJS (xlsx), jsPDF |
| Back-End | Java 17, Spring Boot 4.1, Spring Web MVC, Spring Security, Spring Data JPA/Hibernate, Bean Validation, Auth0 java-jwt, driver JDBC PostgreSQL |
| Analytics | Python, FastAPI, Uvicorn, Pydantic, pandas, NumPy, SciPy, SQLAlchemy, psycopg, python-dotenv |
| Dados | PostgreSQL (Azure Database for PostgreSQL – Flexible Server) |

## Dados e privacidade

Os dados da CTI são confidenciais e usados apenas para fins acadêmicos. Para os exemplos e testes do repositório usamos dados fictícios, como `analytics-python/amostras/clientes.json`. Senhas e chaves ficam em arquivos `.env`, que não são versionados.
