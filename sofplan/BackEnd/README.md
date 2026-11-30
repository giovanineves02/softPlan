# CTI Insights: Back-End

API REST em Java/Spring Boot. É a única porta de entrada do sistema: autentica o usuário, valida tudo o que chega, grava os dados no PostgreSQL e aciona o serviço Python de análise.

| Ambiente | URL |
|---|---|
| Produção | https://softplan-api.onrender.com (Render) |
| Local | http://localhost:8080 |

Visão geral do sistema: [README principal](../../README.md).

## Stack

| Tecnologia | Uso no projeto |
|---|---|
| **Java 17** | linguagem (`java.version` no `pom.xml`) |
| **Spring Boot 4.1** | configuração automática e servidor Tomcat embutido |
| **Spring Web MVC** | controllers REST (`@RestController`) |
| **Spring Security** | autenticação stateless com JWT, senhas com BCrypt, CORS |
| **Spring Data JPA / Hibernate** | repositories e mapeamento das entidades (`ddl-auto=update` cria e ajusta as tabelas) |
| **Bean Validation** | `@NotBlank`, `@Email`, `@Size`, `@Pattern` nos DTOs com `@Valid` |
| **Auth0 java-jwt 4.5** | geração e verificação do token (HMAC256) |
| **Driver JDBC PostgreSQL** | conexão com o Azure Database for PostgreSQL (SSL obrigatório) |
| **H2** (só nos testes) | banco em memória para os testes de integração |

## Funções e regra de ouro

1. **Autenticação e autorização.** `POST /api/auth/login` confere e-mail e senha (BCrypt) e devolve um JWT válido por 1 hora (`JWT_EXPIRATION_MS`). Todas as rotas, exceto login e troca de senha, exigem o header `Authorization: Bearer <token>`. Sem token válido a resposta é `401`.
2. **Validação no servidor.** Os DTOs são validados com `@Valid`, e as regras de negócio ficam nos services: e-mail e código de cliente únicos, nível A/B/C, colunas obrigatórias da planilha.
3. **Persistência.** Grava as contas de acesso (`usuarios`), os consultores e, a cada importação, os clientes, serviços, contratos e um registro de telemetria.
4. **Chamada ao Python.** Depois de gravar a planilha, envia as linhas ao serviço de análise (`POST /etl`) com a chave `X-ETL-Key`. O resultado estatístico fica com o Python (tabela `etl_lotes`).

**Regra de ouro: never trust the client.** O Front-End também valida a planilha, mas só para dar retorno rápido ao usuário. A API pode ser chamada sem passar pela tela (Postman, script, JavaScript alterado no navegador). Por isso o Back-End refaz todas as validações e nunca aceita do cliente um campo que não esteja no DTO, como `id` ou o hash da senha.

## Endpoints

Base: `http://localhost:8080`. Todas as respostas são JSON.

| Método | Rota | Público? | Descrição | Sucesso |
|---|---|---|---|---|
| POST | `/api/auth/login` | sim | `{email, senha}` → `{token, usuario}` | 200 |
| POST | `/api/auth/password/change` | sim | `{email, senhaAnterior, novaSenha}` | 200 |
| GET | `/api/auth/me` | não | dados da conta dona do token | 200 |
| GET | `/api/clientes` · `/api/clientes/{id}` | não | lista ou busca clientes | 200 |
| POST | `/api/clientes` | não | cria cliente | 201 |
| PUT | `/api/clientes/{id}` | não | altera cliente | 200 |
| DELETE | `/api/clientes/{id}` | não | exclui cliente (sem contratos) | 204 |
| GET/POST/PUT/DELETE | `/api/consultores[/{id}]` | não | CRUD de consultores | 200/201/204 |
| GET/POST/PUT/DELETE | `/api/usuarios[/{id}]` | não | CRUD de contas de acesso | 200/201/204 |
| POST | `/api/importacao` | não | recebe a planilha, grava e envia ao Python | 201 |

Exemplos de corpo:

```json
// POST /api/clientes
{ "codigo": "CTI001", "nome": "Metalúrgica Horizonte", "segmento": "Indústria",
  "nivel": "A", "faturamentoAnual": 1850000, "consultorId": 1 }

// POST /api/importacao  (o Front-End manda as linhas lidas da planilha)
{ "nomeArquivo": "clientes.xlsx",
  "dados": [ { "codigoCliente": "CTI001", "nomeCliente": "Metalúrgica Horizonte", "segmento": "Indústria",
               "nivelCliente": "A", "faturamentoAnual": 1850000,
               "servicosContratados": "Internet Dedicada;Firewall", "dataContratacao": "2025-01-15",
               "consultor": "Ana Souza" } ] }
```

Resposta da importação:

```json
{ "sucesso": true, "mensagem": "Planilha gravada no banco: 1 cliente(s) novo(s), ...",
  "nomeArquivo": "clientes.xlsx", "totalRegistros": 1, "clientesCriados": 1, "clientesAtualizados": 0,
  "contratosCriados": 2, "linhasIgnoradas": 0, "etlEnviado": true, "avisos": [] }
```

### Regras da importação (`ImportacaoService`)

- **Colunas obrigatórias:** código do cliente, segmento e nível. Os nomes são comparados sem acento e sem espaço, então `codigoCliente`, `Código Cliente` e `Cliente CTI` funcionam. Se faltar alguma, nada é gravado e a resposta é `422`.
- **Linha sem código:** é ignorada e entra nos avisos.
- **Código repetido na planilha:** as linhas são somadas no mesmo cliente.
- **Cliente que já existe no banco:** é atualizado, não duplicado. Importar a mesma planilha duas vezes não cria registros novos.
- **Faturamento:** aceita `1850000`, `"1.850.000,00"` e `"R$ 1850000"`.
- **Datas:** aceita `2025-01-15`, `15/01/2025` e o número de data do Excel.
- **Serviços:** separados por `;` `,` `|` ou `/`. Cada um vira um `Servico` e um `Contrato` com o cliente.
- **Consultor:** ligado pelo nome, se já estiver cadastrado. Senão o cliente fica sem consultor e o caso entra nos avisos.
- **Transação única:** se algo falhar no meio, o banco desfaz a importação inteira.

### Erros

Todo erro passa pelo `GlobalExceptionHandler` (`@RestControllerAdvice`) e volta no mesmo formato:

```json
{ "status": 409, "erro": "Conflict", "mensagem": "Já existe um cliente com o código CTI001.", "dataHora": "2026-11-30T10:15:00" }
```

| Situação | Exceção | Status |
|---|---|---|
| Planilha vazia ou ilegível | `ExcelInvalidoException` | 400 |
| Falta coluna obrigatória | `ColunaObrigatoriaException` | 422 (+ `colunasFaltando`) |
| Código CTI repetido | `ClienteDuplicadoException` | 409 |
| Campo inválido no JSON | `MethodArgumentNotValidException` | 400 (+ `campos`) |
| JSON malformado / tipo errado | `HttpMessageNotReadableException` | 400 |
| Registro não existe | `ResponseStatusException` | 404 |
| E-mail repetido, registro vinculado | `ResponseStatusException` / `DataIntegrityViolationException` | 409 |
| Sem token ou token inválido | Spring Security | 401 |

## Arquitetura

### Pacotes

```
src/main/java/com/example/Backend/
├── BackendApplication.java      ← @SpringBootApplication (ponto de entrada)
├── GerarHashSenha.java          ← utilitário de linha de comando para gerar hash BCrypt
├── config/        SecurityConfig                       ← regras de acesso, BCrypt, CORS
├── security/      JwtService, JwtAuthenticationFilter  ← gera/valida o token e autentica cada requisição
├── controller/    Auth, Cliente, Consultor, Usuario, Importacao  ← porta HTTP: recebe e devolve JSON
├── service/       Cliente, Consultor, ContaUsuario, PasswordChange, Importacao, PythonEtl  ← regras de negócio
├── repository/    interfaces JpaRepository             ← acesso ao banco (SQL gerado pelo Spring Data)
├── model/         entidades JPA                        ← tabelas
├── dto/           records de entrada e saída           ← o que a API aceita e devolve
└── exception/     exceções da planilha + GlobalExceptionHandler
```

### Fluxo de uma requisição

```mermaid
flowchart LR
    C([Front-End]) -->|"HTTP + Bearer JWT"| F["JwtAuthenticationFilter<br/>valida o token"]
    F --> CT["Controller<br/>@Valid no DTO"]
    CT --> SV["Service<br/>regras + @Transactional"]
    SV --> R["Repository<br/>JpaRepository"]
    R --> DB[("PostgreSQL")]
    SV -->|"PythonEtlService<br/>X-ETL-Key"| PY["Analytics Python"]
    CT -.->|"exceção"| H["GlobalExceptionHandler<br/>JSON de erro"]
    SV -.->|"exceção"| H
```

- **Controller = porta.** Só lê o JSON ou o `{id}` e chama o service. Não acessa o banco.
- **Service = cérebro.** Aplica as regras e decide. Os métodos que gravam usam `@Transactional`.
- **Repository = ponte com o banco.** É uma interface; o Spring cria a implementação. Consultas por nome de método, como `findByCodigoIgnoreCase`.

### Decisões de código

- **Injeção de dependência pelo construtor.** Não usamos `@Autowired` em atributo. As dependências são `final`, o que deixa claro o que cada classe usa e facilita os testes.

  ```java
  public ClienteService(ClienteRepository repository, ConsultorRepository consultorRepository, ...) {
      this.repository = repository; ...
  }
  ```

- **DTOs com `record`.** São imutáveis, curtos e têm as validações no próprio campo. A entidade nunca é exposta diretamente, então a senha não sai na resposta.

  ```java
  public record ClienteRequest(
          @NotBlank(message = "é obrigatório") String codigo,
          @NotBlank(message = "é obrigatório") @Pattern(regexp = "(?i)[ABC]", message = "deve ser A, B ou C") String nivel, ...) { }
  ```

- **Tratamento centralizado de erros.** Nenhum controller tem `try/catch`. As exceções sobem até o `GlobalExceptionHandler`, que escolhe o status e monta a mensagem.
- **Encapsulamento e abstração.** Os atributos das entidades são privados, com getters e setters. `Cliente.calcularFaixaFaturamento()` esconde a regra das faixas: até R$ 360 mil, até R$ 4,8 milhões, ou acima disso.
- **Senhas:** são gravadas só como hash BCrypt e nunca voltam nas respostas.

### Modelo de dados

```mermaid
erDiagram
    CONSULTORES ||--o{ CLIENTES : "atende"
    CLIENTES ||--o{ CONTRATOS : "possui"
    SERVICOS ||--o{ CONTRATOS : "é contratado em"
    CLIENTES ||--o{ INSIGHTS : "gera"
    CONTRATOS ||--o{ INSIGHTS : "gera"
    USUARIOS {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha "hash BCrypt"
    }
    CONSULTORES {
        bigint id PK
        varchar nome
        varchar matricula
        varchar email UK
        varchar senha "hash BCrypt"
    }
    CLIENTES {
        bigint id PK
        varchar codigo UK
        varchar nome
        varchar segmento
        varchar nivel "A, B ou C"
        numeric faturamento_anual
        bigint consultor_id FK
    }
    SERVICOS {
        bigint id PK
        varchar nome
        varchar categoria
    }
    CONTRATOS {
        bigint id PK
        bigint cliente_id FK
        bigint servico_id FK
        date data_inicio
        date data_fim
        numeric valor
    }
    INSIGHTS {
        bigint id PK
        varchar tipo
        varchar descricao
    }
    TELEMETRIAS {
        bigint id PK
        varchar evento "UPLOAD ou PROCESSAMENTO"
        varchar arquivo_nome
        varchar status "SUCESSO ou ERRO"
        timestamp data_hora
        text mensagem
    }
```

### Mapa de classes

| Domínio | Controller | Service | Repository | Model | DTOs |
|---|---|---|---|---|---|
| Autenticação | `AuthController` | `ContaUsuarioService`, `PasswordChangeService` | `ContaUsuarioRepository` | `Usuario` | `LoginRequest`, `PasswordChangeRequest`, `ContaUsuarioDTO` |
| Contas de acesso | `UsuarioController` | `ContaUsuarioService` | `ContaUsuarioRepository` | `Usuario` | `UsuarioRequest`, `ContaUsuarioDTO` |
| Consultores | `ConsultorController` | `ConsultorService` | `ConsultorRepository` | `Consultor` | `ConsultorRequest`, `ConsultorDTO` |
| Clientes | `ClienteController` | `ClienteService` | `ClienteRepository` | `Cliente`, `NivelCliente` | `ClienteRequest`, `ClienteDTO` |
| Importação | `ImportacaoController` | `ImportacaoService`, `PythonEtlService` | `Cliente-`, `Servico-`, `Contrato-`, `TelemetriaRepository` | `Servico`, `Contrato`, `Telemetria` | `ImportacaoRequest`, `ResultadoImportacaoDTO` |
| Segurança | — | `JwtService` | — | — | — |
| Erros | — | — | — | — | `exception/*` |

## Como rodar

```bash
cd sofplan/BackEnd
copy .env.example .env        # Linux/macOS: cp .env.example .env  → preencha os valores
mvnw.cmd spring-boot:run      # Linux/macOS: ./mvnw spring-boot:run
```

A API sobe em http://localhost:8080. Para que a importação chegue à análise, o serviço Python precisa estar rodando antes. Se ele estiver fora do ar, a planilha é gravada mesmo assim e a resposta traz `"etlEnviado": false`.

### Variáveis de ambiente

O Spring lê o arquivo `BackEnd/.env` (`spring.config.import`). Modelo: [`.env.example`](.env.example).

| Variável | Para quê |
|---|---|
| `DB_URL` | URL JDBC, por exemplo `jdbc:postgresql://<servidor>.postgres.database.azure.com:5432/postgres?sslmode=require` |
| `DB_USERNAME` / `DB_PASSWORD` | credenciais do PostgreSQL |
| `JWT_SECRET` | segredo para assinar o token (texto longo e aleatório) |
| `JWT_EXPIRATION_MS` | validade do token (padrão `3600000` = 1 hora) |
| `ETL_URL` | endereço do serviço Python (padrão `http://localhost:8000/etl`) |
| `ETL_API_KEY` | chave enviada no header `X-ETL-Key`; igual à do Python |
| `CORS_ALLOWED_ORIGINS` | front-ends autorizados, separados por vírgula; inclua a URL da Vercel |
| `HIBERNATE_DDL_AUTO` | padrão `update` (cria e ajusta tabelas sem apagar dados) |

### Primeiro usuário

Não existe cadastro público. Isso é proposital, porque os dados de clientes são confidenciais. Para criar a primeira conta:

1. Gere o hash da senha. Ele aparece no terminal; a senha digitada não é exibida.
   ```bash
   mvnw.cmd org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.example.Backend.GerarHashSenha
   ```
2. No DBeaver, conectado ao banco, rode:
   ```sql
   INSERT INTO usuarios (nome, email, senha) VALUES ('Administrador', 'admin@exemplo.com', '<hash gerado>');
   ```
3. Faça login. As próximas contas podem ser criadas por `POST /api/usuarios`, com o token.

### Testes

```bash
mvnw.cmd test -Dtest=ClienteImportacaoApiTests,PasswordChangeServiceTests
```

Os testes sobem a aplicação inteira com H2 em memória (não precisam do Azure) e verificam:
- o CRUD de clientes;
- as respostas 401, 400, 404, 409 e 422;
- a importação: gravação, reimportação sem duplicar e telemetria.

O `BackendApplicationTests` conecta no banco real e só roda com o `.env` configurado.

### Teste manual (Thunder Client / Postman)

1. `POST /api/auth/login` com `{"email": "...", "senha": "..."}` e copie o `token`.
2. Nas próximas requisições, adicione o header `Authorization: Bearer <token>`.
3. `POST /api/clientes` com o JSON de exemplo acima: deve responder `201`. Repita: deve responder `409`.
