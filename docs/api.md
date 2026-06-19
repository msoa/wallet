# API REST — Wallet Service

Versão: **v1**  
Base URL write: `http://localhost:8081`  
Base URL read: `http://localhost:8082`

---

## Visão geral

A API segue **CQRS**: mutações (commands) no serviço `wallet-write`; consultas (queries) no `wallet-read`.

Todos os endpoints de escrita e leitura usam o prefixo `/api/v1/wallets`.

Content-Type: `application/json`

---

## Commands (wallet-write)

### Criar carteira

```
POST /api/v1/wallets
```

**Request body**

```json
{
  "accountId": "00000000-0000-0000-0000-000000000001",
  "currency": "BRL"
}
```

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| `accountId` | UUID | Sim | Referência externa da conta (1:1 com carteira) |
| `currency` | string | Sim | Código ISO 4217 (ex.: `BRL`) |

**Response `201 Created`**

```json
{
  "walletId": "00000000-0000-0000-0000-000000000010",
  "accountId": "00000000-0000-0000-0000-000000000001",
  "balance": 0.00,
  "currency": "BRL",
  "version": 0
}
```

**Erros**

| HTTP | Situação |
|------|----------|
| `400` | Payload inválido (validação) |
| `409` | Carteira já existe para o `accountId` |

---

### Crédito (cash-in)

```
POST /api/v1/wallets/{walletId}/credit
```

**Request body**

```json
{
  "amount": 150.00,
  "currency": "BRL",
  "externalReference": "pix-tx-abc123"
}
```

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| `amount` | decimal | Sim | Valor positivo |
| `currency` | string | Sim | Deve coincidir com a moeda da carteira |
| `externalReference` | string | Não | Referência externa (não logada em claro) |

**Response `200 OK`**

```json
{
  "wallet": {
    "walletId": "00000000-0000-0000-0000-000000000010",
    "accountId": "00000000-0000-0000-0000-000000000001",
    "balance": 150.00,
    "currency": "BRL",
    "version": 1
  },
  "transaction": {
    "transactionId": "00000000-0000-0000-0000-000000000020",
    "type": "CREDIT",
    "amount": 150.00,
    "currency": "BRL",
    "balanceAfter": 150.00,
    "occurredAt": "2026-06-18T12:00:00Z"
  }
}
```

**Erros**

| HTTP | Situação |
|------|----------|
| `400` | Amount inválido ou zero |
| `404` | Carteira não encontrada |
| `409` | Conflito de concorrência (optimistic lock) |
| `422` | Regra de domínio violada |

---

### Débito (cash-out)

```
POST /api/v1/wallets/{walletId}/debit
```

**Request body** — mesmo formato do crédito.

**Response `200 OK`** — mesmo formato do crédito, com `"type": "DEBIT"`.

**Erros adicionais**

| HTTP | Situação |
|------|----------|
| `422` | Saldo insuficiente (`InsufficientBalanceException`) |

---

## Queries (wallet-read)

### Consultar saldo

```
GET /api/v1/wallets/{walletId}/balance
```

**Response `200 OK`**

```json
{
  "walletId": "00000000-0000-0000-0000-000000000010",
  "balance": 100.00,
  "currency": "BRL",
  "version": 2
}
```

---

### Consultar extrato

```
GET /api/v1/wallets/{walletId}/statement
```

**Response `200 OK`**

```json
{
  "walletId": "00000000-0000-0000-0000-000000000010",
  "transactions": [
    {
      "transactionId": "00000000-0000-0000-0000-000000000020",
      "type": "CREDIT",
      "amount": 150.00,
      "currency": "BRL",
      "balanceAfter": 150.00,
      "occurredAt": "2026-06-18T12:00:00Z"
    },
    {
      "transactionId": "00000000-0000-0000-0000-000000000021",
      "type": "DEBIT",
      "amount": 50.00,
      "currency": "BRL",
      "balanceAfter": 100.00,
      "occurredAt": "2026-06-18T12:05:00Z"
    }
  ]
}
```

Transações ordenadas por `occurredAt` ascendente (append-only).

---

## Formato de erro

```json
{
  "code": 422,
  "message": "Insufficient balance for debit operation",
  "errors": []
}
```

Validação de entrada (`400`):

```json
{
  "code": 400,
  "message": "Validation failed",
  "errors": ["amount: must be greater than 0"]
}
```

---

## Concorrência

Operações de crédito e débito usam **optimistic locking** via coluna `version`:

1. Leitura da carteira com versão atual
2. Mutação no domínio (versão incrementada)
3. Persistência com `UPDATE ... WHERE version = expected`
4. Conflito → retry automático (até 3 tentativas) ou `409 Conflict`

Isso evita que duas requisições de débito simultâneas consumam o mesmo saldo.

---

## OpenAPI

Swagger UI disponível em:

- Write: `http://localhost:8081/swagger-ui.html`
- Read: `http://localhost:8082/swagger-ui.html`

OpenAPI JSON: `/v3/api-docs`

---

## Matriz CQRS × OperationType

| Operação HTTP | Tipo | OperationType | Fallback DB |
|---------------|------|---------------|-------------|
| Criar carteira | Command | CREATE | FAIL |
| Crédito / Débito | Command | UPDATE | FAIL |
| Saldo | Query | GET | ALTERNATIVE_ROUTE |
| Extrato | Query | FIND | ALTERNATIVE_ROUTE |

Detalhes de fallback: [.cursor/rules/fallback.mdc](../.cursor/rules/fallback.mdc)
