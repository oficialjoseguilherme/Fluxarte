# Fluxarte

Plataforma web de streaming de produções artísticas e culturais (Uirá).

---

## Como iniciar localmente com Docker

### 1. Ambiente de produção local (`docker-compose.prod.yml`)

1. Copie `.env.example` para `.env` e preencha suas credenciais e segredos locais (nunca versione o `.env`).
2. Defina as variáveis de ambiente obrigatórias na sessão (ou no `.env`) antes de subir os contêineres:
   - `DB_URL`, `DB_USER`, `DB_PASSWORD`
   - `JWT_SECRET` (chave aleatória forte, mínimo 32 caracteres)
   - `CORS_ALLOWED_ORIGINS` (origem permitida para o frontend)
   - `PORT` (opcional, porta exposta do backend)
3. Execute o build e suba os serviços:

```powershell
docker compose -f docker-compose.prod.yml up -d --build
```

Para buildar e atualizar cada serviço separadamente:

```powershell
# Apenas backend
docker compose -f docker-compose.prod.yml build app
docker compose -f docker-compose.prod.yml up -d --no-deps app
docker compose -f docker-compose.prod.yml restart frontend

# Apenas frontend
docker compose -f docker-compose.prod.yml build frontend
docker compose -f docker-compose.prod.yml up -d --no-deps frontend
```

- Aplicação web: http://localhost:5173
- Verificação básica de saúde e catálogo:

```powershell
Invoke-WebRequest -Uri "http://localhost:5173/api/health" -UseBasicParsing
Invoke-WebRequest -Uri "http://localhost:5173/api/obras" -UseBasicParsing
```

### 2. Ambiente de desenvolvimento (`docker-compose.yml`)

Sobe banco local em contêiner, backend e frontend com hot reload (exigindo `JWT_SECRET` definido no ambiente).

```powershell
docker compose up -d --build
```

---

## Testes automatizados

### Backend

Os testes utilizam banco em memória isolado (`perfil test`), sem impacto em ambientes externos:

```powershell
# Windows
cmd.exe /d /c mvnw.cmd test

# Linux / macOS
./mvnw test
```

Os relatórios ficam em `target/surefire-reports`.

### Frontend

```powershell
npm --prefix frontend run lint
npm --prefix frontend run build
```

---

## Documentação

- Índice de documentação: [docs/README.md](docs/README.md)
- Modelagem de dados: [docs/DIAGRAMA_ER.mmd](docs/DIAGRAMA_ER.mmd)
- Guia do frontend: [frontend/README.md](frontend/README.md)
