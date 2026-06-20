# Como usar o Cursor de forma eficiente

*Guia prático vinculado ao Wallet Service — versão com links internos*

> Versão para publicação externa (autocontida): [cursor-guide-public.md](cursor-guide-public.md)

---

## 1. Por que o Cursor não é “só um chat com IA”

O Cursor é uma IDE com agente integrado capaz de **ler o código**, **editar arquivos**, **executar terminal** e **manter contexto do projeto**. Este repositório foi construído sessão a sessão seguindo [AGENTS.md](../AGENTS.md) e as rules em [`.cursor/rules/`](../.cursor/rules/) — não com um único prompt monolítico.

Prompts massivos (*“crie microserviço completo com DDD, TDD, Spring, Docker e CI”*) geram alucinação e inconsistência. A alternativa é **contexto persistente** + **prompts por fase**.

### Modos essenciais

| Modo | Quando usar | Exemplo neste repo |
|------|-------------|-------------------|
| **Ask** | Revisar rules, entender fluxo | Análise de [fallback.mdc](../.cursor/rules/fallback.mdc) vs [arquiteture.mdc](../.cursor/rules/arquiteture.mdc) |
| **Plan** | Decidir antes de implementar | Inicialização GitHub, gaps de SCA no AGENTS.md |
| **Agent** | Implementar fases | Fases 2–5 do [AGENTS.md](../AGENTS.md) |

### Contexto persistente vs. sessão

```mermaid
flowchart TB
    subgraph persistent [Contexto persistente]
        Rules[Cursor Rules .mdc]
        AgentsMd[AGENTS.md]
        Index[Indexador de arquivos]
    end
    subgraph session [Sessão]
        Prompt[Prompt da fase]
        Agent[Agent Mode]
        Output[Artefato da fase]
    end
    Rules --> Agent
    AgentsMd --> Prompt
    Index --> Agent
    Prompt --> Agent
    Agent --> Output
    Output -->|colar na próxima fase| Prompt
```

---

## 2. Rules e AGENTS.md neste projeto

### Rules ativas

| Rule | Arquivo | Escopo |
|------|---------|--------|
| Arquitetura | [arquiteture.mdc](../.cursor/rules/arquiteture.mdc) | `alwaysApply` — stack, DDD, resiliência |
| Domínio | [domain.mdc](../.cursor/rules/domain.mdc) | `alwaysApply` — Kotlin puro, aggregates |
| TDD | [tdd.mdc](../.cursor/rules/tdd.mdc) | `alwaysApply` — Red/Green/Refactor, Kotest |
| Fallback | [fallback.mdc](../.cursor/rules/fallback.mdc) | `alwaysApply` — matriz operação × integração |
| Segurança | [security.mdc](../.cursor/rules/security.mdc) | `globs: gradle/**` — SCA, CVEs |

**Manutenção real:** `fallback.mdc` continha referências a outro domínio (Cart). O agente cruzou com `arquiteture.mdc` e alinhou ao Wallet (`WalletChangeResult`, `TRUST_WALLET`, matriz completa).

### AGENTS.md

Orquestra a [esteira de 5 fases](../AGENTS.md). Regra de ouro:

> *Não repetir constraints das rules nos prompts — injetar apenas contexto específico da tarefa.*

Detalhes de setup e comandos Gradle: [development.md](development.md).

---

## 3. Esteira de cinco fases — Wallet

```mermaid
flowchart LR
    F1[Fase1 Markdown] --> F2[Fase2 domain/]
    F2 --> F3[Fase3 test Red]
    F3 --> F4[Fase4 Green]
    F4 --> F5[Fase5 infra API]
    F5 --> Done[PR merge-ready]
```

| Fase | Artefato principal | Documentação |
|------|-------------------|--------------|
| 1 — Fundação | [wallet-bounded-context.md](architecture/wallet-bounded-context.md) | Bounded context, CQRS, pacotes |
| 2 — Domínio | [`domain/`](../domain/) | `Wallet`, `Money`, ports |
| 3 — Red | [`domain/src/test/`](../domain/src/test/) | `WalletTest`, `MoneyTest` |
| 4 — Green | Domínio + [`core/feature/`](../core/src/main/kotlin/com/wallet/feature/) | Use cases |
| 5 — Blindagem | [`backend/`](../backend/), R2DBC, Docker | [api.md](api.md), [docker.md](docker.md) |

Status das fases: [docs/README.md](README.md#status-das-fases).

### Prompts de referência

**Fase 1** — ver [AGENTS.md § Fase 1](../AGENTS.md#fase-1--fundação-contexto-e-arquitetura):

```
@AGENTS.md
Inicie o desenvolvimento do sub-sistema Wallet.
Requisitos: 1 conta = 1 carteira; crédito/débito; saldo ≥ 0; transações imutáveis.
Gere bounded context e árvore de pacotes — sem código Kotlin.
```

**Fase 3** — ver [tdd.mdc](../.cursor/rules/tdd.mdc):

```
@.cursor/rules/tdd.mdc
Escreva testes para Wallet: saldo zero, crédito, débito, saldo insuficiente, valor negativo.
Apenas src/test/ — proibido src/main/.
```

**Fase 5** — ver [AGENTS.md § Fase 5](../AGENTS.md#fase-5--blindagem-performance-segurança-resiliência):

```
@AGENTS.md
Fase 5: REST, R2DBC, optimistic lock, validação de entrada, logs sem PII.
```

### Debugging com agente (persistência R2DBC)

Sintoma: saldo atualizado, `transactions` vazia. Investigação em [`WalletRepositoryImpl`](../core/src/main/kotlin/com/wallet/common/repository/wallet/WalletRepositoryImpl.kt):

- `TransactionEntityRepository.save()` fazia UPDATE silencioso em UUID novo
- Correção: `insert()` explícito + [`TransactionalOperator`](../core/src/main/kotlin/com/wallet/common/repository/wallet/R2dbcConfiguration.kt)

Guia de execução local: [docker.md](docker.md).

---

## 4. Segurança, recursos e checklist

### SCA neste repo

- Rule: [security.mdc](../.cursor/rules/security.mdc)
- Monitoramento: [Dependabot](../.github/dependabot.yml) (Gradle + GitHub Actions)
- Validação pós-bump: `./gradlew clean build test`

Seção detalhada: [development.md § Segurança de dependências](development.md#segurança-de-dependências).

### Checklist rápido

1. [Cursor Docs](https://cursor.com/docs)
2. Rules + [AGENTS.md](../AGENTS.md)
3. Fase 1 sem código → artefato em `docs/architecture/`
4. Uma fase por sessão; `@` no artefato anterior
5. `./gradlew test` nas fases 3–5
6. Revisar CVEs (Dependabot / advisories) antes do merge

---

## Referências

- [cursor-guide-public.md](cursor-guide-public.md) — versão para Medium/blog/PDF
- [development.md](development.md) — setup, TDD, troubleshooting
- [AGENTS.md](../AGENTS.md) — esteira completa
