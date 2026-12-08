# Frontend Fluxarte

Interface web em React, TypeScript, Tailwind CSS e Vite.

## Execução com Docker

Na raiz do repositório, com `.env` configurado:

```powershell
docker compose up --build -d
```

Acesse http://localhost:5173. Para acompanhar logs ou encerrar:

```powershell
docker compose logs -f frontend app
docker compose down
```

Para build estático servido via contêiner:

```powershell
docker compose -f docker-compose.prod.yml up -d --build
```

Para deploy estático separado, defina `VITE_API_BASE_URL` no ambiente de build com a URL da API.

## Execução local sem contêiner

Com a API rodando localmente, execute em `frontend/`:

```powershell
npm.cmd ci --include=dev
npm.cmd run dev
```

## Lint e build de produção

```powershell
npm.cmd run lint
npm.cmd run build
```
