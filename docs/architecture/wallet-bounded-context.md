# Fase 1 — Carteira Digital (Wallet): Fundação

> Índice geral: [docs/README.md](../README.md) · API: [docs/api.md](../api.md)

Documento de arquitetura produzido conforme [AGENTS.md](../../AGENTS.md) — Fase 1 (Contexto e Arquitetura).

---

## Bounded Contexts

| Contexto | Responsabilidade | Aggregates principais |
|----------|------------------|----------------------|
| **Wallet** (Gestão de Carteira Digital) | Ciclo de vida da carteira, saldo atual e histórico imutável de transações vinculados a uma conta | `Wallet` (root), `Transaction` (entidade) |

### Linguagem ubíqua

| Termo | Definição |
|-------|-----------|
| **Conta (Account)** | Identidade externa; referência `AccountId` — **1 conta : 1 carteira** |
| **Carteira (Wallet)** | Aggregate root; detentora do saldo e das transações |
| **Saldo (Balance)** | Valor monetário atual; **nunca negativo** |
| **Crédito (Cash-in)** | Entrada de valor; gera transação `CREDIT` |
| **Débito (Cash-out)** | Saída de valor; gera transação `DEBIT`; falha se saldo insuficiente |
| **Transação (Transaction)** | Registro **imutável** e append-only de toda alteração de saldo (event sourcing) |
| **Extrato (Statement)** | Projeção/consulta ordenada das transações de uma carteira |

### Fronteira do contexto

**Dentro do BC Wallet:**

- Criação da carteira (vinculada a `AccountId`)
- Crédito, débito, invariante de saldo ≥ 0
- Persistência append-only de transações (event sourcing)
- Consulta de saldo e extrato

**Fora do BC Wallet (integrações upstream/downstream):**

- Cadastro/gestão de contas (`AccountId` é referência opaca)
- Meios de pagamento, antifraude, conciliação bancária
- Autenticação/autorização (JWT propagado; ownership validado na application layer)
- Notificações, relatórios analíticos

**Regra de fronteira:** o Wallet **não** cria contas nem processa pagamentos externos — apenas registra movimentações e expõe saldo/extrato.

---

## Aggregates principais

| Aggregate | Responsabilidade | Invariantes |
|-----------|------------------|-------------|
| **Wallet** | Saldo, versão (concorrência otimista), vínculo 1:1 com conta | Saldo ≥ 0; toda mutação gera `Transaction`; `AccountId` único por carteira |
| **Transaction** (entidade dentro do agregado) | Registro imutável de movimentação | Append-only; tipo (`CREDIT`/`DEBIT`), valor, timestamp, referência externa opcional |

### Event sourcing

O saldo é **derivado** das transações (snapshot + log de eventos). Toda operação de write persiste primeiro a transação imutável, depois atualiza o snapshot de saldo na mesma unidade transacional. Domain events em `domain/.../event/` (ex.: `WalletCreated`, `WalletCredited`, `WalletDebited`).

---

## Árvore de pacotes

Contexto DDD: `com.wallet.wallet` (pacote `{context}` = `wallet`).

```
wallet/
├── domain/                                      # Kotlin puro — sem Spring
│   └── src/main/kotlin/com/wallet/wallet/
│       ├── model/                               # Wallet, Transaction, Money, WalletId, AccountId
│       ├── event/                               # WalletCreated, WalletCredited, WalletDebited
│       ├── exception/                           # WalletDomainException, InsufficientBalanceException
│       ├── port/                                # WalletRepository, TransactionRepository
│       └── service/
├── validation/
│   └── src/main/kotlin/com/wallet/wallet/       # Validators HTTP
├── core/
│   └── src/main/kotlin/com/wallet/
│       ├── feature/wallet/                      # Use cases
│       ├── provider/wallet/                     # Adapters
│       ├── pipeline/                            # OperationType
│       └── common/
│           ├── repository/wallet/               # R2DBC impl, *Entity
│           └── extension/
├── backend/
│   └── src/main/kotlin/com/wallet/
│       ├── controller/wallet/
│       ├── dto/wallet/
│       └── config/
├── wallet-write/                                # Deployable CQRS — commands
│   └── src/main/kotlin/com/wallet/
├── wallet-read/                                 # Deployable CQRS — queries
│   └── src/main/kotlin/com/wallet/
└── coverage/                                    # JaCoCo aggregation (Fase 5)
```

---

## Dependências entre camadas

```
Presentation (backend/, wallet-read/, wallet-write/)
    → Application (core/feature/)
        → Domain (domain/)
            ↑
Infrastructure (core/provider/, core/common/repository/) implements ports
```

| De | Para | Permitido |
|----|------|-----------|
| `wallet-write` / `wallet-read` | `backend` | Sim — bootstrap HTTP |
| `backend` | `core`, `validation` | Sim |
| `backend` | `domain` | **Não** — via use cases |
| `core/feature` | `domain`, `core/provider` | Sim |
| `core/provider`, `core/common/repository` | `domain` | Sim — implementa ports |
| `validation` | `domain` (tipos) | Sim |
| `domain` | qualquer módulo externo | **Não** — Kotlin stdlib only |

---

## Commands / Queries

| Operação | Tipo | Contexto | OperationType | Módulo deploy | Fallback DB |
|----------|------|----------|---------------|---------------|-------------|
| Criar carteira | **Command** | Wallet | CREATE | `wallet-write` | FAIL |
| Crédito (cash-in) | **Command** | Wallet | UPDATE | `wallet-write` | FAIL |
| Débito (cash-out) | **Command** | Wallet | UPDATE | `wallet-write` | FAIL |
| Consultar saldo | **Query** | Wallet | GET | `wallet-read` | ALTERNATIVE_ROUTE (S3) |
| Consultar extrato | **Query** | Wallet | FIND | `wallet-read` | ALTERNATIVE_ROUTE (S3) |

### Fluxo write (commands)

```
WalletWriteController → Validator → UseCase → ProviderAdapter → Postgres (+ append Transaction)
```

### Fluxo read (queries)

```
WalletReadController → UseCase → ProviderAdapter → Postgres (fallback S3 em indisponibilidade)
```

---

## Decisões registradas

- **1:1 Account-Wallet:** enforced via unique constraint em `AccountId` na infra (Fase 5); domínio recebe `AccountId` como VO
- **Event sourcing:** transações append-only; saldo como snapshot otimizado para reads + reconstrução possível a partir do log
- **Concorrência:** coluna `version` no aggregate `Wallet` (optimistic locking)
- **Próxima fase:** Fase 2 — modelagem tática em `domain/` (Kotlin puro, sem Spring)

---

## Checklist Fase 1

- [x] Domain isolado de frameworks (`domain/` sem Spring)
- [x] CQRS respeitado (`wallet-read` / `wallet-write` separados)
- [x] Fronteira do BC Wallet definida (conta externa, transações imutáveis, saldo ≥ 0)
