# Ambiente local — Docker Compose

Infraestrutura local para desenvolvimento: **PostgreSQL** (fonte primária) e **LocalStack** (S3 fallback).

---

## Serviços

| Serviço | Container | Porta | Função |
|---------|-----------|-------|--------|
| `postgres` | `wallet-postgres` | 5432 | Banco primário (R2DBC) |
| `localstack` | `wallet-localstack` | 4566 | S3 fallback (`wallet-fallback`) |

---

## Subir infraestrutura

```bash
# Na raiz do projeto
cp .env.example .env          # opcional — defaults já funcionam
docker compose up -d

# Verificar saúde
docker compose ps
docker compose logs -f localstack
```

### Health checks

```bash
# PostgreSQL
docker exec wallet-postgres pg_isready -U wallet -d wallet

# LocalStack
curl -s http://localhost:4566/_localstack/health | jq .

# S3 bucket criado pelo init script
docker exec wallet-localstack awslocal s3 ls
# Esperado: wallet-fallback
```

---

## Executar aplicações (host)

Com a infra rodando no Docker, suba os serviços Kotlin na máquina local:

```bash
# Terminal 1 — writes
SPRING_PROFILES_ACTIVE=write,local ./gradlew :wallet-write:bootRun

# Terminal 2 — reads
SPRING_PROFILES_ACTIVE=read,local ./gradlew :wallet-read:bootRun
```

Ou exporte variáveis do `.env`:

```bash
set -a && source .env && set +a
SPRING_PROFILES_ACTIVE=write,local ./gradlew :wallet-write:bootRun
```

---

## Variáveis de ambiente

Ver [.env.example](../.env.example). Principais:

| Variável | Default | Descrição |
|----------|---------|-----------|
| `DB_HOST` | `localhost` | Host Postgres |
| `DB_PORT` | `5432` | Porta Postgres |
| `AWS_S3_ENDPOINT` | `http://localhost:4566` | Endpoint LocalStack |
| `AWS_S3_BUCKET` | `wallet-fallback` | Bucket S3 fallback |
| `AWS_ACCESS_KEY_ID` | `test` | Credencial LocalStack |
| `AWS_SECRET_ACCESS_KEY` | `test` | Credencial LocalStack |

---

## Init LocalStack

Script em `docker/localstack/init/01-create-bucket.sh` — executado automaticamente quando o LocalStack fica ready:

- Cria bucket `wallet-fallback` (ou valor de `AWS_S3_BUCKET`)

---

## Parar e limpar

```bash
# Parar containers (preserva volumes)
docker compose down

# Parar e remover volumes (reset completo)
docker compose down -v
```

---

## Troubleshooting

### Porta 5432 em uso

Altere no `.env`:

```
DB_PORT=5433
```

E no `docker-compose.yml` o mapping `${DB_PORT:-5432}:5432` já usa a variável.

### LocalStack não cria bucket

```bash
docker exec wallet-localstack awslocal s3 mb s3://wallet-fallback
```

### App não conecta ao Postgres

Confirme que `DB_HOST=localhost` (apps rodam no host, não dentro do compose).

---

## Diagrama

```
┌─────────────────┐     R2DBC      ┌──────────────────┐
│  wallet-write   │───────────────▶│    postgres      │
│  :8081 (host)   │                │    :5432         │
└─────────────────┘                └──────────────────┘
┌─────────────────┐     R2DBC      ▲
│  wallet-read    │───────────────▶│
│  :8082 (host)   │                │
└────────┬────────┘                │
         │ S3 fallback (reads)     │
         └────────────────────────▶┌──────────────────┐
                                   │   localstack     │
                                   │   :4566 (S3)     │
                                   └──────────────────┘
```
