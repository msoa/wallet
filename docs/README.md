# Documentação — Wallet Service

Índice central da documentação do projeto.

---

## Documentos

| Documento | Descrição |
|-----------|-----------|
| [README.md](../README.md) | Visão geral, início rápido, links |
| [architecture/wallet-bounded-context.md](architecture/wallet-bounded-context.md) | Bounded context, pacotes DDD, CQRS, decisões |
| [api.md](api.md) | Contrato REST v1 — endpoints, payloads, erros |
| [development.md](development.md) | Setup, TDD, convenções, troubleshooting |
| [cursor-guide.md](cursor-guide.md) | Guia Cursor (links internos ao Wallet) |
| [cursor-guide-public.md](cursor-guide-public.md) | Guia Cursor — versão para publicação externa |
| [docker.md](docker.md) | Docker Compose — PostgreSQL + LocalStack |
| [AGENTS.md](../AGENTS.md) | Esteira de desenvolvimento (5 fases) |

---

## Rules (Cursor)

| Rule | Arquivo |
|------|---------|
| Arquitetura | [.cursor/rules/arquiteture.mdc](../.cursor/rules/arquiteture.mdc) |
| Domínio DDD | [.cursor/rules/domain.mdc](../.cursor/rules/domain.mdc) |
| TDD | [.cursor/rules/tdd.mdc](../.cursor/rules/tdd.mdc) |
| Fallback | [.cursor/rules/fallback.mdc](../.cursor/rules/fallback.mdc) |
| Segurança (SCA) | [.cursor/rules/security.mdc](../.cursor/rules/security.mdc) |

Guia de uso do Cursor com este projeto: [cursor-guide.md](cursor-guide.md)

---

## Diagrama de módulos

```mermaid
flowchart TB
    subgraph deploy [Deployables]
        WW[wallet-write :8081]
        WR[wallet-read :8082]
    end

    subgraph presentation [Presentation]
        BE[backend]
        VA[validation]
    end

    subgraph application [Application]
        FE[core/feature]
    end

    subgraph infrastructure [Infrastructure]
        REPO[core/common/repository]
    end

    subgraph domain_layer [Domain]
        DOM[domain]
    end

    WW --> BE
    WR --> BE
    BE --> VA
    BE --> FE
    VA --> DOM
    FE --> DOM
    FE --> REPO
    REPO --> DOM
```

---

## Status das fases

| Fase | Status | Artefato principal |
|------|--------|-------------------|
| 1 — Fundação | Concluída | `docs/architecture/wallet-bounded-context.md` |
| 2 — Domínio | Concluída | `domain/` — `Wallet`, `Money`, ports |
| 3 — Red | Concluída | `WalletTest`, `MoneyTest` |
| 4 — Green + Refactor | Concluída | Domínio + use cases |
| 5 — Blindagem | Concluída | R2DBC, REST, optimistic lock, deployables |
