# Deploy do SAUF (produção para a banca)

Decisão em [DECISOES.md](DECISOES.md), D-110. Este roteiro sobe a versão de produção usada na
banca de 1 e 2/12/2026.

| Parte | Onde | Custo |
|---|---|---|
| API (`sauf-api`) | Railway, plano Trial, com o `Dockerfile` deste repositório | US$ 5 de crédito por 30 dias |
| Front (`sauf-web-front`) | Vercel, plano Hobby | grátis |
| Banco | Supabase, **projeto novo só de produção** | grátis |
| E-mail ("esqueci minha senha") | Brevo, API HTTP | grátis (300 e-mails por dia) |
| Carga de dados | `sauf-scraper` rodando no computador de alguém do time, apontando para a API de produção | — |

## 0. Antes de começar

- **O que vai para produção é a `main`.** Faça o merge, antes do deploy, das branches que precisam aparecer na banca
  (calendário, dados manuais, cursos, simulados etc.). O Railway e a Vercel publicam a `main` a cada push.
- **Contas:** Railway (já criada com `emailsaufbr@gmail.com`), Vercel, Supabase e Brevo. Use a mesma conta do time
  em todas, para ninguém depender do e-mail pessoal de um integrante.
- **GitHub:** o Railway e a Vercel precisam do app deles instalado na organização `SAUF-BR`, com acesso aos
  repositórios `sauf-api` e `sauf-web-front`. Quem é owner da organização aprova isso na primeira vez.
- Gere os segredos de produção, diferentes dos de dev:
  - `SAUF_JWT_SECRET`: `openssl rand -base64 32`
  - `SAUF_API_KEY`: `openssl rand -base64 32` (o scraper usa o mesmo valor)

## 1. Supabase de produção

Um projeto novo, vazio. O projeto atual já recebeu migrations de branches que não estão na `main`, e por isso a
API da `main` não sobe nele sem truques no Flyway (ver a nota da D-107).

1. Supabase > New project. Região **South America (São Paulo)**. Guarde a senha do banco.
2. Project Settings > Database > Connection string > **Session pooler**, formato **JDBC**.
3. Monte as variáveis (o usuário do pooler é `postgres.<project-ref>`):
   ```
   SAUF_DB_URL=jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require
   SAUF_DB_USER=postgres.<project-ref>
   SAUF_DB_PASSWORD=<senha do banco>
   ```
4. Não crie tabelas. O Flyway cria tudo na primeira subida da API.

## 2. Brevo (e-mail)

O Railway bloqueia SMTP no Trial, então o e-mail sai pela API HTTP do Brevo (`BrevoEnvioEmail`).

1. Crie a conta no Brevo com `emailsaufbr@gmail.com`.
2. Senders, domains & IPs > Senders > **Add a sender** com `emailsaufbr@gmail.com` e confirme pelo link que chega
   na caixa de entrada.
3. SMTP & API > **API keys** > Generate a new API key. Guarde a chave (`xkeysib-...`).
4. Variáveis:
   ```
   SAUF_MAIL_PROVEDOR=brevo
   SAUF_BREVO_API_KEY=xkeysib-...
   SAUF_MAIL_FROM=SAUF <emailsaufbr@gmail.com>
   ```

Com remetente `@gmail.com`, o Brevo pode reescrever o endereço de envio por causa das regras anti-spoofing (DMARC) do
Gmail, e o e-mail tem mais chance de cair no spam. Com domínio próprio, verifique o domínio no Brevo e troque o
remetente para algo como `SAUF <nao-responda@seu-dominio>`.

## 3. API no Railway

1. Railway > New project > **GitHub Repository** > `SAUF-BR/sauf-api`, branch `main`.
2. O Railway lê o `railway.json`: faz o build pelo `Dockerfile` e só considera o deploy pronto quando
   `GET /api/v1/areas` responde (até 5 minutos, por causa da primeira migration).
3. Em **Variables**, cadastre:

   | Variável | Valor |
   |---|---|
   | `SAUF_DB_URL`, `SAUF_DB_USER`, `SAUF_DB_PASSWORD` | do passo 1 |
   | `SAUF_DB_POOL_MAX` | `5` |
   | `SAUF_JWT_SECRET` | gerado no passo 0 |
   | `SAUF_COOKIE_SECURE` | `true` |
   | `SAUF_API_KEY` | gerado no passo 0 |
   | `SAUF_CORS_ORIGENS` | endereço do front, ex.: `https://sauf.com.br,https://www.sauf.com.br` |
   | `SAUF_ADMIN_EMAILS` | e-mails dos administradores, separados por vírgula |
   | `SAUF_MAIL_PROVEDOR`, `SAUF_BREVO_API_KEY`, `SAUF_MAIL_FROM` | do passo 2 |
   | `STRIPE_SECRET_KEY`, `STRIPE_PRICE_BASIC`, `STRIPE_PRICE_PLUS` | do Stripe em **modo teste** |
   | `STRIPE_WEBHOOK_SECRET` | do passo 6 |
   | `STRIPE_URL_SUCESSO`, `STRIPE_URL_CANCELAMENTO`, `STRIPE_URL_RETORNO_PORTAL` | as mesmas rotas, com o endereço do front em produção |

   Não defina `PORT`: o Railway define sozinho e a API lê (`server.port=${PORT:8080}`).
4. Settings > Networking > **Generate Domain** para ter um endereço `*.up.railway.app` e testar:
   `https://<endereço>/api/v1/areas` e `https://<endereço>/api/v1/swagger`.
5. Com domínio próprio: Settings > Networking > **Custom Domain** > `api.seu-dominio`, e crie no DNS o registro
   CNAME que o Railway mostrar.

**Memória:** o `Dockerfile` limita o heap a 512 MB (`JAVA_OPTS`). O Trial permite até 1 GB por serviço. Acompanhe
em Metrics depois da carga de dados. Se a API reiniciar por falta de memória, suba para `-Xmx640m`.

## 4. Front na Vercel

1. Vercel > Add New > Project > `SAUF-BR/sauf-web-front`. O `vercel.json` já define Vite, o build e o
   fallback das rotas da SPA para o `index.html`.
2. Environment Variables (Production):
   ```
   VITE_API_URL=https://api.seu-dominio/api/v1
   ```
   Não defina `VITE_MOCK_ASSINATURA` em produção.
3. Settings > Domains > `seu-dominio` (e `www`). A Vercel mostra os registros de DNS.

### O cookie de login e o domínio

A sessão é um cookie `HttpOnly` com `SameSite=Lax`. O navegador só o envia se o front e a API forem do **mesmo
site**:

- **Com domínio próprio** (`seu-dominio` na Vercel e `api.seu-dominio` no Railway): funciona como está.
- **Sem domínio** (`*.vercel.app` e `*.up.railway.app` são sites diferentes): o login quebra. Plano B: a Vercel
  repassa `/api` para o Railway, e para o navegador tudo fica no mesmo site. Acrescente ao `vercel.json`, **antes**
  da regra do `index.html`:
  ```json
  { "source": "/api/:path*", "destination": "https://<endereço>.up.railway.app/api/:path*" }
  ```
  e use `VITE_API_URL=/api/v1` e `SAUF_CORS_ORIGENS=https://<projeto>.vercel.app`.

## 5. Carga de dados

Com a API no ar, no `sauf-scraper`, ajuste o `.env`:

```
SAUF_API_BASE_URL=https://api.seu-dominio
SAUF_API_KEY=<o mesmo do passo 0>
```

Rode na ordem do README do scraper: `censo` → spiders (UEM, UEL, UTFPR, UFSC, UFSM) → `igc` → `sisu` → calendário →
dados manuais e questões. O POST do censo leva alguns minutos (`SAUF_API_TIMEOUT_SECONDS=300`).

Para a conta de homologação (assinatura Plus), rode `docs/homologacao/usuario-homologacao.sql` no SQL Editor do
Supabase de produção **depois** da primeira subida da API.

## 6. Stripe (modo teste)

Developers > Webhooks > Add endpoint: `https://api.seu-dominio/api/v1/webhooks/stripe`, com os mesmos eventos usados
no `stripe listen` local (ver README). Copie o `whsec_...` para `STRIPE_WEBHOOK_SECRET` no Railway.

## 7. Conferência antes da banca

- [ ] `GET /api/v1/areas` e o Swagger respondem pelo domínio da API
- [ ] O front abre pelo domínio, e recarregar (F5) numa rota interna não dá 404
- [ ] Cadastro, login, F5 continua logado, logout
- [ ] "Esqueci minha senha" entrega o código por e-mail
- [ ] Foto de perfil aparece
- [ ] Universidades, cursos, calendário e simulados com dados
- [ ] Checkout do Stripe em modo teste (cartão `4242 4242 4242 4242`) ativa o plano
- [ ] Rotas de admin com uma conta de `SAUF_ADMIN_EMAILS`
- [ ] Uso de memória estável em Metrics e crédito do Trial em "Project Usage"

## 8. Depois da banca

O crédito do Trial acaba em 30 dias (ou quando os US$ 5 acabarem) e o serviço para. Para manter no ar, passe
para o Hobby (US$ 5/mês com US$ 5 de uso incluso).
