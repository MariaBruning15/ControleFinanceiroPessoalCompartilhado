## Implantação

| Parte | Onde | Link |
|---|---|---|
| Frontend (React) | Vercel | https://SEU-APP.vercel.app |
| Backend (Spring Boot) | Render / Railway | https://SEU-BACKEND.onrender.com |
| Banco de dados (MySQL) | Railway / Aiven / TiDB Cloud | (privado) |

**Acesse o sistema:** https://SEU-APP.vercel.app

> Se o backend estiver em plano gratuito, a primeira requisição depois de um tempo parado pode levar cerca de 1 minuto.

### Variáveis de ambiente

**Frontend (Vercel)**

| Variável | Exemplo |
|---|---|
| `REACT_APP_API_URL` | `https://SEU-BACKEND.onrender.com` |

**Backend (Render/Railway)**

| Variável | Para que serve |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://HOST:PORTA/NOME_DO_BANCO?useSSL=true&serverTimezone=UTC` |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | credenciais do MySQL |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | conta Gmail e **senha de app** (e-mail de recuperação de senha) |
| `GEMINI_API_KEY` | chave da API do Gemini (insights com IA) |
| `APP_FRONTEND_URL` | `https://SEU-APP.vercel.app` (link do e-mail de recuperação) |
| `CORS_ALLOWED_ORIGINS` | `https://SEU-APP.vercel.app` |
| `PORT` | definida pela própria hospedagem |

Nenhuma credencial fica no repositório: o `application-secrets.properties` está no `.gitignore`.