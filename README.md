# Mercúrio — Controle Financeiro Colaborativo

Sistema web para controle de finanças pessoais e compartilhadas. O usuário organiza receitas e despesas em **carteiras**, convida outras pessoas com diferentes níveis de permissão, acompanha o saldo em tempo real, gera relatórios mensais e recebe uma **análise financeira por IA** (Google Gemini).

- 🔗 **Deploy (front-end):** `https://mercurio-cyan.vercel.app/`
- 🔗 **API em produção:** `https://controlefinanceiropessoalcompartilhado.onrender.com`
- 📘 **Documentação da API (Swagger UI):** `http://localhost:8080/swagger-ui.html`
- 📄 **Especificação OpenAPI (JSON):** `http://localhost:8080/v3/api-docs`

---

## Sumário

1. [Funcionalidades](#funcionalidades)
2. [Arquitetura](#arquitetura)
3. [Tecnologias](#tecnologias)
4. [Como rodar localmente](#como-rodar-localmente)
5. [Variáveis de ambiente](#variáveis-de-ambiente)
6. [Documentação da API](#documentação-da-api)
7. [Principais decisões de projeto](#principais-decisões-de-projeto)
8. [Estrutura de pastas](#estrutura-de-pastas)
9. [Autores](#autores)

---

## Funcionalidades

- **Autenticação:** cadastro, login, recuperação e redefinição de senha por e-mail, alteração de senha e edição de perfil.
- **Carteiras compartilhadas:** criar, editar e excluir carteiras; adicionar membros e alterar papéis (`DONO`, `EDITOR`, `VISUALIZADOR`).
- **Transações:** receitas e despesas por carteira, com categorias personalizadas.
- **Dashboard:** resumo de saldo, receitas e despesas da carteira.
- **Atualização em tempo real:** quando um membro lança uma transação, os demais veem a mudança sem recarregar (Server-Sent Events), com indicador de quem está online.
- **Relatórios mensais:** resumo por categoria, maiores despesas e comparação com o mês anterior; exportação em **CSV** e **impressão/PDF**.
- **Análise com IA:** o relatório do mês é enviado ao Gemini, que devolve um diagnóstico e sugestões em português.
- **PWA / modo offline:** service worker e banner de aviso quando a conexão cai.

## Arquitetura

O projeto é dividido em duas aplicações independentes que se comunicam por uma API REST (JSON):

```
┌──────────────────────┐   HTTPS / JSON    ┌───────────────────────────┐
│  Front-end (React)   │ ────────────────▶ │  Back-end (Spring Boot)   │
│  porta 3000          │ ◀──────────────── │  porta 8080               │
│  axios + JWT Bearer  │   SSE (eventos)   │                           │
└──────────────────────┘                   │  Controller               │
                                           │     ↓ DTOs validados      │
                                           │  Service (regras/permissões)
                                           │     ↓                     │
                                           │  Repository (Spring Data) │
                                           └───────┬───────────┬───────┘
                                                   │           │
                                             ┌─────▼────┐  ┌───▼──────────────┐
                                             │  MySQL   │  │ APIs externas    │
                                             │          │  │ Gemini · SMTP    │
                                             └──────────┘  └──────────────────┘
```

**Back-end** em camadas: `controller` (HTTP) → `service` (regras de negócio e controle de acesso por carteira) → `repository` (persistência). Entradas e saídas trafegam em `dto`, nunca em entidades. Erros são padronizados no `GlobalExceptionHandler`.

**Front-end** em React com páginas por rota (`pages/`), componentes reutilizáveis (`components/`), uma camada de `services/` (um serviço por recurso, todos sobre uma instância única do axios) e rotas privadas protegidas por `PrivateRoute`.

**Modelo de dados (principais entidades):** `Usuario`, `Carteira`, `CarteiraMembro` (relaciona usuário, carteira e papel), `Categoria`, `Transacao` (tipo `RECEITA` ou `DESPESA`) e `TokenRedefinicaoSenha`.

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Front-end | React, React Router, Axios, CSS, service worker (PWA) |
| Back-end | Java, Spring Boot 3 (Web, Security, Data JPA, Validation, Mail), OAuth2 Resource Server (JWT), BCrypt |
| Banco de dados | MySQL |
| Integrações | Google Gemini API (análise por IA), SMTP (e-mails de recuperação de senha) |
| Documentação | OpenAPI / Swagger UI (springdoc) |

## Como rodar localmente

### Pré-requisitos

- **Java 17+** (o back-end usa Spring Boot 3)
- **Node.js 18+** e npm
- **MySQL 8+** em execução
- Chave da API do Gemini (opcional, só para a análise com IA): https://aistudio.google.com/apikey
- Conta de e-mail com senha de aplicativo (opcional, só para recuperação de senha)

### 1. Clonar o repositório

```bash
git clone <URL-DO-REPOSITORIO>
cd <PASTA-DO-PROJETO>
```

### 2. Back-end

```bash
cd backend

# Defina as variáveis de ambiente (veja a tabela abaixo). Exemplo no Linux/macOS:
export JWT_SECRET="$(openssl rand -base64 48)"
export DB_USERNAME=root
export DB_PASSWORD=sua_senha
export GEMINI_API_KEY=sua_chave          # opcional

./mvnw spring-boot:run
```

No Windows (PowerShell):

```powershell
$env:JWT_SECRET="um-segredo-aleatorio-com-pelo-menos-32-caracteres"
$env:DB_PASSWORD="sua_senha"
$env:GEMINI_API_KEY="sua_chave"
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`. O banco `financeiro` é criado automaticamente se não existir. O Swagger fica em `http://localhost:8080/swagger-ui.html`.

> ⚠️ Sem `JWT_SECRET` (mínimo de 32 caracteres) a aplicação **se recusa a iniciar**. Isso é intencional.

### 3. Front-end

```bash
cd frontend
npm install
npm start
```

A aplicação abre em `http://localhost:3000`. Para apontar para outra API, crie um arquivo `.env` na pasta do front-end:

```
REACT_APP_API_URL=http://localhost:8080
```

### 4. Primeiro acesso

1. Acesse `http://localhost:3000/cadastro` e crie uma conta.
2. Faça login, crie uma carteira e lance transações.
3. Em **Relatórios**, use **Analisar com IA** (requer `GEMINI_API_KEY`).

## Variáveis de ambiente

### Back-end

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `JWT_SECRET` | **Sim** | — | Segredo de assinatura do JWT (HS256), mínimo 32 caracteres. |
| `JWT_TTL_MINUTES` | Não | `60` | Validade do token, em minutos. |
| `DB_URL` | Não | `jdbc:mysql://localhost:3306/financeiro?...` | URL JDBC do MySQL. |
| `DB_USERNAME` | Não | `root` | Usuário do banco. |
| `DB_PASSWORD` | Não | *(vazio)* | Senha do banco. |
| `JPA_DDL_AUTO` | Não | `update` | Estratégia do Hibernate. Em produção, prefira `validate`. |
| `JPA_SHOW_SQL` | Não | `false` | Exibe o SQL no log. |
| `PORT` | Não | `8080` | Porta HTTP. |
| `CORS_ALLOWED_ORIGINS` | Não | `http://localhost:3000` | Origens permitidas (separadas por vírgula). |
| `APP_FRONTEND_URL` | Não | `http://localhost:3000` | URL do front, usada nos links dos e-mails. |
| `MAIL_USERNAME` | Não* | — | Conta SMTP (Gmail). *Necessária para recuperação de senha. |
| `MAIL_PASSWORD` | Não* | — | **Senha de aplicativo** do Gmail (não a senha da conta). |
| `GEMINI_API_KEY` | Não* | — | Chave da API Gemini. *Necessária para a análise com IA. |

### Front-end

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `REACT_APP_API_URL` | Não | `http://localhost:8080` | URL base da API. |

> 🔒 **Nunca versione segredos.** Mantenha `.env` e `application-secrets.properties` no `.gitignore` e use variáveis de ambiente (ou o gerenciador de segredos da plataforma de deploy).

## Documentação da API

A API é documentada com **OpenAPI 3** e exposta via **Swagger UI**:

- Local: `http://localhost:8080/swagger-ui.html`
- Produção: `<LINK-DA-API>/swagger-ui.html`

Para testar rotas protegidas no Swagger: faça `POST /auth/login`, copie o `token` da resposta e clique em **Authorize**, informando o token.

### Resumo dos endpoints

| Recurso | Método e rota | Acesso |
|---|---|---|
| **Autenticação** | `POST /auth/register` · `POST /auth/login` | Público |
| **Senha** | `POST /senha/esqueci-senha` · `POST /senha/redefinir` | Público |
| **Usuário** | `GET/PUT /usuarios/me` · `PATCH /usuarios/me/password` | JWT |
| **Carteiras** | `GET/POST /carteiras` · `GET/PUT/DELETE /carteiras/{id}` | JWT |
| **Membros** | `GET/POST /carteiras/{id}/members` · `PATCH/DELETE /carteiras/{id}/members/{userId}` | JWT (por papel) |
| **Categorias** | `GET/POST /categorias` · `PUT/DELETE /categorias/{id}` | JWT |
| **Transações** | `GET/POST /carteiras/{walletId}/transacoes` · `GET/PUT/DELETE .../{id}` · `GET .../resumo-dashboard` | JWT (por papel) |
| **Dashboard** | `GET /carteiras/{carteiraId}/summary` | JWT |
| **Relatórios** | `GET /carteiras/{carteiraId}/relatorios/mensal?mes=yyyy-MM` | JWT |
| **Análise por IA** | `POST /carteiras/{carteiraId}/relatorios/analise-ia?mes=yyyy-MM` | JWT |
| **Tempo real (SSE)** | `POST /carteiras/{walletId}/eventos/ticket` · `GET /carteiras/{walletId}/eventos` | JWT / ticket |

## Principais decisões de projeto

- **JWT stateless em vez de sessão.** A API não guarda estado de sessão e o token vai no cabeçalho `Authorization: Bearer`. Por isso o CSRF está desabilitado: o navegador não anexa esse cabeçalho sozinho em requisições cross-site.
- **Segredos só por ambiente.** O `JWT_SECRET` é obrigatório e validado na inicialização. É melhor falhar ao subir do que rodar com um segredo fraco.
- **Senhas com BCrypt (custo 12).** Contas antigas com senha em texto puro são migradas de forma transparente no primeiro login.
- **Mensagens de erro genéricas e anti-enumeração.** O login responde sempre "e-mail ou senha inválidos" e a recuperação de senha dá a mesma resposta exista o e-mail ou não. Detalhes técnicos ficam apenas no log do servidor.
- **Rate limiting** em login, cadastro, recuperação de senha e análise por IA, contra força bruta, spam de e-mails e consumo descontrolado da API paga do Gemini. (Contador em memória: com mais de uma instância, use Redis ou o limite do gateway.)
- **Controle de acesso por papel dentro da carteira.** `DONO`, `EDITOR` e `VISUALIZADOR` são verificados na camada de serviço, não só na rota.
- **SSE em vez de WebSocket** para o tempo real. A comunicação é unidirecional (servidor → cliente), mais simples e compatível com HTTP comum. Como o `EventSource` não envia cabeçalhos, a conexão é autenticada por um **ticket de uso único**, evitando expor o JWT na URL.
- **Proteção contra prompt injection na análise por IA.** Textos digitados por usuários (descrições, categorias) são higienizados antes de entrar no prompt e tratados explicitamente como dados não confiáveis.
- **CORS com lista explícita de origens** e cabeçalhos HTTP de segurança (CSP, `X-Frame-Options`, `nosniff`, HSTS, `Referrer-Policy`).
- **DTOs com validação** (`jakarta.validation`) nas entradas, sem expor entidades JPA.
- **Camada de serviços única no front-end** sobre uma instância do axios, que centraliza o envio do token e o tratamento de sessão expirada (401).

## Estrutura de pastas

```
backend/src/main/java/com/ifpr/backend/
├── config/        # Segurança, CORS, agendamentos
├── controller/    # Endpoints REST
├── dto/           # Objetos de entrada e saída
├── exception/     # Exceções e handler global
├── model/         # Entidades JPA e enums
├── repository/    # Spring Data JPA
├── security/      # JWT, rate limit, ticket SSE
└── service/       # Regras de negócio, Gemini, e-mail

frontend/src/
├── components/    # Card, modais, banner offline, análise IA...
├── configs/       # axios
├── hooks/         # useCarteiraAoVivo (SSE)
├── pages/         # Login, Dashboard, Carteiras, Transações, Relatórios...
├── routes/        # PrivateRoute
└── services/      # Um serviço por recurso da API
```

## Autores
- Maria Eduarda Fiorenzano Bruning