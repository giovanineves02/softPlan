# CTI Insights: Front-End

Interface web do CTI Insights. O usuário faz login, envia a planilha de clientes, vê os problemas encontrados nos dados, acompanha os dashboards e mantém os cadastros de clientes e consultores.

| Ambiente | URL |
|---|---|
| Produção (Vercel) | _a preencher após o deploy_ |
| Local | http://localhost:5173 |

Visão geral do sistema e ordem para subir as camadas: [README principal](../../README.md).

## Stack

| Tecnologia | Uso no projeto |
|---|---|
| **Vue 3** (Composition API, `<script setup>`) | Componentes e telas (`ref`, `reactive`, `computed`, `onMounted`) |
| **Vite 8** | Servidor de desenvolvimento, build e proxy `/api` → `localhost:8080` |
| **Vue Router 4** | Rotas públicas e privadas, guard de login, lazy loading das páginas |
| **Pinia** | Estado centralizado da planilha importada (`store/uploadStore.js`) |
| **Tailwind CSS 4** | Estilo por classes utilitárias, layout responsivo (`sm:`, `md:`, `xl:`) |
| **Chart.js + vue-chartjs** | Gráficos do dashboard (rosca por segmento, barras por nível) |
| **SheetJS (xlsx)** | Leitura de `.xlsx`, `.xls` e `.csv` no navegador |
| **jsPDF + jspdf-autotable** | Exportação do relatório de validação em PDF |
| **Fetch API** | Chamadas HTTP, centralizadas em `composables/useApi.js` |

> As requisições usam a Fetch API nativa do navegador em vez do Axios. O `useApi.js` cumpre o papel de uma instância configurada do Axios: define a URL base, envia o token, converte para JSON e padroniza os erros.

## Funções da camada

| Função | Onde |
|---|---|
| **Login** com e-mail e senha; o token JWT fica no `localStorage` | `views/Login.vue`, `composables/useApi.js` |
| **Troca de senha** (exige a senha atual) | `views/Login.vue`, `views/Configuracoes.vue` |
| **Proteção de rotas**: páginas privadas só abrem com token válido; token vencido ou 401 levam de volta ao login | `router/index.js`, `useApi.js` |
| **Leitura e validação da planilha** no navegador | `views/upload.vue`, `store/uploadStore.js` |
| **Envio das linhas tratadas** para `POST /api/importacao`, mostrando o resultado e os avisos do servidor | `store/uploadStore.js`, `views/upload.vue` |
| **Dashboard** com indicadores e gráficos | `views/Dashboard.vue` |
| **Relatório de validação** (tabela de ocorrências + PDF) | `views/Relatorio.vue` |
| **Gestão de cadastros**: CRUD de clientes e de consultores | `views/Clientes.vue`, `views/Consultores.vue` |

Não há tela de cadastro público. Novas contas de acesso são criadas pela API (`/api/usuarios`) por quem já está logado (ver o README do Back-End).

### O Front-End não acessa o banco

O navegador só conversa com a API Java (`/api/...`). Credenciais do banco, regras de negócio e a chave do serviço Python ficam no servidor. Qualquer coisa que estivesse no Front-End poderia ser lida por quem abrisse o DevTools.

### Por que validar no front, se o servidor também valida?

A validação no navegador existe pela **usabilidade**. O usuário vê na hora, antes de enviar, que a linha 12 tem um e-mail inválido ou que o segmento "IND." será padronizado para "Indústria". Ela não **substitui** a validação do servidor: qualquer pessoa pode chamar a API sem passar pela tela, por exemplo com o Postman, ou alterar o JavaScript no navegador. Por isso o Back-End valida tudo de novo ("never trust the client").

Validações feitas no navegador (`uploadStore.tratarDados`):

| Regra | Exemplo |
|---|---|
| Formato do arquivo | só `.xlsx`, `.xls` ou `.csv` |
| Espaços desnecessários | `"  Campinas "` → `"Campinas"` |
| Campo obrigatório vazio | célula em branco é apontada na linha e coluna |
| E-mail inválido ou repetido | `ana@` é inválido; o mesmo e-mail em duas linhas é apontado |
| Telefone fora do padrão | precisa ter de 10 a 13 dígitos |
| Data fora do padrão | valor que não é uma data reconhecida |
| Segmento padronizado | `"IND."`, `"INDUSTRIA"` → `"Indústria"` |
| Nível em maiúsculas | `"a"` → `"A"` |
| Registro duplicado | linha idêntica a outra é apontada |

## Estrutura e código

### Árvore de `src/`

```
src/
├── main.js                  ← cria o app e registra Pinia e Router
├── App.vue                  ← escolhe o layout: páginas privadas usam AppLayout
├── style.css                ← Tailwind
├── assets/                  ← imagens
├── layouts/
│   └── AppLayout.vue        ← Sidebar + <main> das páginas logadas
├── components/
│   ├── Header.vue           ← cabeçalho da página inicial
│   ├── Footer.vue
│   ├── Sidebar.vue          ← menu lateral e botão "Sair"
│   └── BrandMark.vue        ← logotipo
├── router/
│   └── index.js             ← rotas, meta.requiresAuth, guard de login, título da aba
├── store/
│   └── uploadStore.js       ← estado da planilha: leitura, validação, indicadores, envio
├── composables/
│   └── useApi.js            ← camada de serviço HTTP (token, JSON, erros)
└── views/
    ├── Landing.vue          ← página inicial pública
    ├── Login.vue            ← login e troca de senha
    ├── upload.vue           ← importar planilha
    ├── Relatorio.vue        ← ocorrências da validação + PDF
    ├── Dashboard.vue        ← indicadores e gráficos
    ├── Clientes.vue         ← CRUD de clientes
    ├── Consultores.vue      ← CRUD de consultores
    ├── Configuracoes.vue    ← troca de senha
    └── NotFound.vue         ← página 404
```

### Fluxo View → Store → Service → API

```mermaid
flowchart LR
    V["View<br/>(upload.vue, Dashboard.vue,<br/>Clientes.vue...)"] -->|"ações e leitura do estado"| S["Store Pinia<br/>uploadStore.js"]
    V -->|"CRUD simples"| SV
    S -->|"api('/api/importacao')"| SV["Service<br/>composables/useApi.js"]
    SV -->|"fetch + Authorization: Bearer"| API[("API Spring Boot<br/>/api/...")]
    API -->|"{ data } ou { error }"| SV
```

- **View**: desenha a tela e reage a eventos. Não monta requisições.
- **Store (Pinia)**: guarda o estado que várias telas compartilham. A planilha lida em `upload.vue` é usada pelo `Dashboard.vue` e pelo `Relatorio.vue` sem ler o arquivo de novo.
- **Service (`useApi.js`)**: o único lugar que chama `fetch`. Toda chamada devolve `{ data, error }`. No erro 401, o token é apagado e o usuário volta ao login.
- As telas de CRUD (`Clientes.vue`, `Consultores.vue`) chamam o service direto, porque o estado delas é local.

Exemplo de uso do service:

```js
import { api } from '../composables/useApi'

const { data, error } = await api('/api/clientes', { method: 'POST', body: { codigo: 'CTI001', ... } })
if (error) mensagem.value = error.message   // mensagem que veio do Back-End
```

### Princípios aplicados

- **Separação de responsabilidades:** a tela não sabe como o HTTP funciona (fica no `useApi.js`) nem como a planilha é validada (fica no `uploadStore.js`).
- **Componentização:** o layout (`AppLayout`, `Sidebar`, `Header`, `Footer`) é reaproveitado em várias páginas, e cada página é um componente.
- **Estado centralizado:** os dados da planilha ficam num único store Pinia. Indicadores como `totalLinhas`, `linhasComErro` e `dadosDashboard` são getters calculados a partir dele.
- **Lazy loading:** páginas privadas são carregadas com `import()` só quando abertas.
- **Acessibilidade:** um `<h1>` por página, `<label for>` nos campos e `role="alert"` nas mensagens de erro.

### Mapa de arquivos por domínio

| Domínio | Arquivos |
|---|---|
| Autenticação | `views/Login.vue`, `views/Configuracoes.vue`, `composables/useApi.js` (token), `router/index.js` (guard), `components/Sidebar.vue` (sair) |
| Importação e validação | `views/upload.vue`, `store/uploadStore.js` |
| Análise | `views/Dashboard.vue`, `views/Relatorio.vue` |
| Cadastros | `views/Clientes.vue`, `views/Consultores.vue` |
| Navegação e layout | `App.vue`, `layouts/AppLayout.vue`, `components/*`, `views/Landing.vue`, `views/NotFound.vue` |

## Rotas

| Rota | Página | Login? |
|---|---|---|
| `/` | Landing | não |
| `/login` | Login | não (logado vai para `/dashboard`) |
| `/dashboard` | Dashboard | sim |
| `/upload` | Importar planilha | sim |
| `/relatorio` | Relatório | sim |
| `/clientes` | Clientes | sim |
| `/consultores` | Consultores | sim |
| `/configuracoes` | Configurações | sim |
| qualquer outra | 404 | não |

## Como rodar

```bash
cd sofplan/FrontEnd
npm install
npm run dev        # http://localhost:5173
npm run build      # gera dist/ para produção
```

O Back-End precisa estar rodando em `localhost:8080`. Em desenvolvimento, o `vite.config.js` repassa `/api` para ele.

### Variáveis de ambiente

| Variável | Quando usar | Exemplo |
|---|---|---|
| `VITE_API_URL` | Produção, quando a API está em outro domínio. Em dev fica vazia (usa o proxy). | `https://cti-insights-api.exemplo.com` |

Copie `.env.example` para `.env` e preencha.

### Deploy na Vercel

1. Importe o repositório na Vercel com **Root Directory** = `sofplan/FrontEnd`.
2. Framework: Vite. Build: `npm run build`. Output: `dist`.
3. Em *Environment Variables*, defina `VITE_API_URL` com a URL pública do Back-End.
4. O `vercel.json` redireciona todas as rotas para `index.html`, para o Vue Router funcionar ao recarregar a página.
5. No Back-End, inclua a URL da Vercel em `CORS_ALLOWED_ORIGINS`.
