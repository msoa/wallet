# Guia de Desenvolvimento

Este documento descreve como desenvolver, testar e contribuir para o Wallet Service.

---

## Pré-requisitos

| Ferramenta | Versão |
|------------|--------|
| JDK | 21 |
| Gradle | 9.1.0 (wrapper incluído) |
| Docker | Para PostgreSQL local |
| IDE | IntelliJ IDEA ou VS Code com extensão Kotlin |

---

## Setup local

```bash
git clone <repo-url> wallet
cd wallet

# Infraestrutura (PostgreSQL + LocalStack S3)
cp .env.example .env
docker compose up -d

# Build
./gradlew clean build

# Testes de domínio
./gradlew :domain:test

# Subir serviços (com profile local)
SPRING_PROFILES_ACTIVE=write,local ./gradlew :wallet-write:bootRun   # :8081
SPRING_PROFILES_ACTIVE=read,local  ./gradlew :wallet-read:bootRun   # :8082
```

Guia completo Docker: [docker.md](docker.md)

O schema SQL é aplicado automaticamente via `core/src/main/resources/schema.sql` na inicialização (`spring.sql.init.mode=always`).

---

## Esteira de desenvolvimento (5 fases)

Orquestrada por [AGENTS.md](../AGENTS.md):

| Fase | Objetivo | Onde escrever |
|------|----------|---------------|
| **1 — Fundação** | Bounded contexts, pacotes, CQRS | Markdown (`docs/architecture/`) |
| **2 — Domínio** | Aggregates, VOs, ports, events | `domain/src/main/` |
| **3 — Red** | Testes que falham | `domain/src/test/` |
| **4 — Green + Refactor** | Implementação mínima | `domain/`, `core/feature/` |
| **5 — Blindagem** | API, R2DBC, resiliência | `backend/`, `core/provider/`, deployables |

**Regra de ouro:** na fase Red, **proibido** alterar `src/main/`.

---

## Comandos Gradle

```bash
./gradlew clean build              # build completo
./gradlew test                     # todos os testes unitários
./gradlew :domain:test             # testes de domínio
./gradlew :core:integrationTest    # testes de integração (quando existirem)
./gradlew lintKotlin               # kotlinter (se habilitado)
./gradlew dependencyCheckAggregate --no-parallel --no-configuration-cache  # scan CVE
./gradlew :wallet-write:bootJar    # JAR executável write
./gradlew :wallet-read:bootJar     # JAR executável read
```

Relatório SCA: `build/reports/dependency-check/dependency-check-report.html`

---

## Estrutura de pacotes

```
com.wallet.wallet          # Bounded context Wallet (domain)
com.wallet.feature.wallet  # Use cases (application)
com.wallet.common.*        # Infra compartilhada (repository, exception, extension)
com.wallet.controller.*    # REST controllers (presentation)
com.wallet.wallet.dto      # Request DTOs (validation)
com.wallet.dto.wallet      # Response DTOs (backend)
```

### Dependências entre módulos

```
wallet-write / wallet-read → backend → core → domain
                              ↓
                          validation → domain
```

**Proibido:** `backend` → `domain` direto (exceto mappers de resposta que usam tipos do domínio).

---

## TDD

Framework: **Kotest** + **kotest-assertions** (engine JUnit 5).

### Domínio — `DescribeSpec`

```kotlin
class WalletTest : DescribeSpec({
    describe("Wallet debit") {
        context("when balance is insufficient") {
            it("should throw InsufficientBalanceException") {
                shouldThrow<InsufficientBalanceException> { /* ... */ }
            }
        }
    }
})
```

### Application — `FunSpec` + MockK

Use cases testados com ports mockados; controllers com `@WebFluxTest`.

Ciclo completo: [.cursor/rules/tdd.mdc](../.cursor/rules/tdd.mdc)

---

## Convenções de código

| Camada | Convenção |
|--------|-----------|
| Domain | `Wallet`, `Money`, `WalletRepository` (port) |
| Application | `CreditWalletUseCase`, `OptimisticRetryExecutor` |
| Infrastructure | `WalletRepositoryImpl`, `WalletEntity` |
| Presentation | `WalletWriteController`, `*Request`, `*Response` |

- **Imutabilidade:** `val` por padrão; aggregates retornam nova instância
- **IDs tipados:** `@JvmInline value class` (`WalletId`, `AccountId`, etc.)
- **Coroutines:** `suspend fun` em controllers, use cases e repositórios
- **Commits:** Conventional Commits — `feat(domain): ...`, `feat(wallet-write): ...`

Detalhes: [.cursor/rules/arquiteture.mdc](../.cursor/rules/arquiteture.mdc)

---

## Persistência

### Schema

```sql
-- wallets: id, account_id (UNIQUE), balance_amount, currency, version, created_at
-- transactions: id, wallet_id, type, amount, currency, balance_after, occurred_at, external_reference
```

### Optimistic locking

- Coluna `version` em `wallets` com `@Version` (Spring Data R2DBC)
- Use cases de mutação usam `OptimisticRetryExecutor` (max 3 retries)
- Conflito → `409 Conflict`

### Transacionalidade

`WalletRepositoryImpl.save()` é `@Transactional` — atualiza wallet e append de transações na mesma unidade.

---

## Logging e PII

Extensões em `core/.../extension/Logger.kt`:

| Função | Uso |
|--------|-----|
| `infoWithContext` | Fluxo normal |
| `warnWithContext` | 4xx, retries |
| `errorWithContext` | 5xx, falhas |
| `logFailure` | `WalletFailureException` |

Chaves filtradas (`SENSITIVE_LOG_KEYS`): `accountId`, `externalReference`, `token`, `cpf`, etc.

**Nunca** logar `accountId` ou `externalReference` em claro — usar apenas `walletId`.

---

## Resiliência (Fase 5)

Configuração base em `application.yml`:

- **Circuit breaker** `database` — Resilience4j
- **Retry** `database` — apenas reads (GET, FIND)
- **Fallback matrix** — [.cursor/rules/fallback.mdc](../.cursor/rules/fallback.mdc)

Writes (CREATE, UPDATE) → fallback `FAIL` (sem degradar consistência).

---

## Cursor Rules

Rules ativas em `.cursor/rules/`:

| Rule | Escopo |
|------|--------|
| `arquiteture.mdc` | Stack, camadas, resiliência, erros |
| `domain.mdc` | DDD tático, Kotlin puro |
| `tdd.mdc` | Red → Green → Refactor |
| `fallback.mdc` | Matriz operação × integração × estratégia |
| `security.mdc` | SCA, CVEs, upgrades de dependências |

Persona e esteira: [AGENTS.md](../AGENTS.md)

---

## Segurança de dependências

Scan OWASP antes de merge (Fase 5 ou PR com alteração em `gradle/**`):

```bash
./gradlew dependencyCheckAggregate --no-parallel --no-configuration-cache
./gradlew clean build test   # após bump de versão
```

Política: CVE HIGH/CRITICAL (CVSS ≥ 7.0) bloqueiam merge. Correções em `gradle/libs.versions.toml`. Detalhes: [.cursor/rules/security.mdc](../.cursor/rules/security.mdc)

**CI GitHub:** cadastre o secret `NVD_API_KEY` em Settings → Secrets and variables → Actions (chave em https://nvd.nist.gov/developers/request-an-api-key). Local: `export NVD_API_KEY=...` ou `gradle.properties.local`.

---

## Troubleshooting

### Build falha com Kotlin Build Tools API

Se `./gradlew build` falhar com `ClasspathEntrySnapshotter$Settings`, verifique:

```properties
# gradle.properties
kotlin.incremental.useClasspathSnapshot=false
kotlin.compiler.runViaBuildToolsApi=false
```

Versão Kotlin atual do projeto: ver `gradle/libs.versions.toml`.

### Conexão R2DBC recusada

Confirme PostgreSQL rodando e variáveis `DB_*` corretas. Teste:

```bash
docker exec -it wallet-pg psql -U wallet -d wallet -c '\dt'
```

### Porta em uso

Altere `SERVER_PORT` ou pare processos nas portas 8081/8082.
