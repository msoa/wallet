# Wallet Service

Microserviço de **Carteira Digital** — gestão de saldo e transações com arquitetura **DDD**, **CQRS** e **TDD**.

Uma conta possui uma única carteira. O serviço expõe operações de crédito, débito, consulta de saldo e extrato, com persistência append-only de transações (event sourcing) e **optimistic locking** para concorrência.

---

## Stack

| Tecnologia | Versão |
|------------|--------|
| Kotlin | 2.0.21 |
| JVM | 21 |
| Gradle | 9.1.0 |
| Spring Boot WebFlux | 3.5.15 |
| R2DBC PostgreSQL | — |
| Kotest | 5.7.2 |
| Resilience4j | 2.1.0 |

---

## Módulos

```
wallet/
├── domain/           # Domínio puro (Kotlin, sem Spring)
├── validation/       # Validators e DTOs de entrada HTTP
├── core/             # Use cases, repositórios R2DBC, resiliência
├── backend/          # Controllers REST, OpenAPI, exception handler
├── wallet-write/     # Deployable CQRS — commands (porta 8081)
├── wallet-read/      # Deployable CQRS — queries  (porta 8082)
└── coverage/         # Agregação JaCoCo (Fase 5)
```

### Fluxo de camadas

```
Controller (suspend) → Validator → Use Case → Repository (R2DBC)
```

---

## Início rápido

### Pré-requisitos

- JDK 21
- Docker e Docker Compose

### Infraestrutura local (Docker Compose)

```bash
cp .env.example .env          # opcional
docker compose up -d          # PostgreSQL + LocalStack (S3)
docker compose ps             # verificar health
```

| Serviço | Porta | Função |
|---------|-------|--------|
| `postgres` | 5432 | Banco primário |
| `localstack` | 4566 | S3 fallback (`wallet-fallback`) |

Detalhes: [docs/docker.md](docs/docker.md)

### Build e testes

```bash
./gradlew clean build        # build completo
./gradlew :domain:test       # testes de domínio

# Com infra Docker rodando:
SPRING_PROFILES_ACTIVE=write,local ./gradlew :wallet-write:bootRun   # :8081
SPRING_PROFILES_ACTIVE=read,local  ./gradlew :wallet-read:bootRun   # :8082
```

### Variáveis de ambiente

| Variável | Default | Descrição |
|----------|---------|-----------|
| `DB_HOST` | `localhost` | Host PostgreSQL |
| `DB_PORT` | `5432` | Porta PostgreSQL |
| `DB_NAME` | `wallet` | Nome do banco |
| `DB_USER` | `wallet` | Usuário |
| `DB_PASSWORD` | `wallet` | Senha |
| `SERVER_PORT` | `8081` / `8082` | Porta HTTP |
| `AWS_S3_ENDPOINT` | `http://localhost:4566` | LocalStack S3 |
| `AWS_S3_BUCKET` | `wallet-fallback` | Bucket fallback |
| `AWS_ACCESS_KEY_ID` | `test` | Credencial LocalStack |
| `AWS_SECRET_ACCESS_KEY` | `test` | Credencial LocalStack |

---

## API REST

Base path: `/api/v1/wallets`

| Operação | Método | Serviço | Endpoint |
|----------|--------|---------|----------|
| Criar carteira | `POST` | write | `/api/v1/wallets` |
| Crédito | `POST` | write | `/api/v1/wallets/{walletId}/credit` |
| Débito | `POST` | write | `/api/v1/wallets/{walletId}/debit` |
| Consultar saldo | `GET` | read | `/api/v1/wallets/{walletId}/balance` |
| Consultar extrato | `GET` | read | `/api/v1/wallets/{walletId}/statement` |

Documentação detalhada: [docs/api.md](docs/api.md)

OpenAPI (Swagger UI): `http://localhost:8081/swagger-ui.html` ou `http://localhost:8082/swagger-ui.html`

### Exemplo de fluxo

```bash
# 1. Criar carteira
curl -s -X POST http://localhost:8081/api/v1/wallets \
  -H 'Content-Type: application/json' \
  -d '{"accountId":"00000000-0000-0000-0000-000000000001","currency":"BRL"}'

# 2. Crédito
curl -s -X POST http://localhost:8081/api/v1/wallets/{walletId}/credit \
  -H 'Content-Type: application/json' \
  -d '{"amount":150.00,"currency":"BRL"}'

# 3. Débito
curl -s -X POST http://localhost:8081/api/v1/wallets/{walletId}/debit \
  -H 'Content-Type: application/json' \
  -d '{"amount":50.00,"currency":"BRL"}'

# 4. Saldo
curl -s http://localhost:8082/api/v1/wallets/{walletId}/balance

# 5. Extrato
curl -s http://localhost:8082/api/v1/wallets/{walletId}/statement
```

---

## Regras de negócio

- **1 conta : 1 carteira** — `AccountId` único por carteira
- **Saldo nunca negativo** — débito falha com `422` se insuficiente
- **Transações imutáveis** — toda alteração de saldo gera registro append-only
- **Concorrência otimista** — coluna `version` + retry automático (até 3 tentativas)

---

## Documentação

| Documento | Conteúdo |
|-----------|----------|
| [docs/architecture/wallet-bounded-context.md](docs/architecture/wallet-bounded-context.md) | Bounded context, pacotes, CQRS |
| [docs/api.md](docs/api.md) | Contrato REST, payloads, códigos de erro |
| [docs/development.md](docs/development.md) | Esteira TDD, build, convenções |
| [docs/docker.md](docs/docker.md) | Docker Compose — Postgres + LocalStack |
| [AGENTS.md](AGENTS.md) | Chain of Prompts — fases de desenvolvimento |
| [.cursor/rules/](.cursor/rules/) | Regras de arquitetura, domínio, TDD, fallback |

---

## Esteira de desenvolvimento

```
Fase 1 (Fundação) → Fase 2 (Domínio) → Fase 3 (Red) → Fase 4 (Green) → Fase 5 (Blindagem)
```

Detalhes em [AGENTS.md](AGENTS.md) e [docs/development.md](docs/development.md).

---

## Segurança e observabilidade

- Validação de entrada via Jakarta Validation antes dos use cases
- Logs **não expõem PII** — chaves sensíveis filtradas (`accountId`, `externalReference`, tokens)
- Actuator: `/actuator/health`, `/actuator/info`
- Resilience4j configurado para circuit breaker e retry em reads (ver `application.yml`)

---

## Licença

Projeto interno — uso restrito à organização.
