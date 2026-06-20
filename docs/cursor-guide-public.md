# Como usar o Cursor de forma eficiente

*Guia prático para desenvolvedores — do primeiro prompt à esteira de produção*

Desenvolver com IA não é substituir o engenheiro — é **mudar onde o esforço cognitivo se concentra**. Você deixa de digitar boilerplate e passa a definir fronteiras, validar invariantes e revisar decisões de arquitetura. O Cursor acelera essa troca quando há estrutura; sem ela, só acelera o caos.

Este artigo resume o que aprendi construindo um microserviço de carteira digital (Wallet) em Kotlin, com DDD, TDD, Spring WebFlux, R2DBC e scan de vulnerabilidades — usando **Cursor Rules**, **AGENTS.md** e uma **esteira de cinco fases** de prompts. O código está no GitHub; aqui o foco é o *como* trabalhar com a ferramenta.

---

## 1. Por que o Cursor não é “só um chat com IA”

O Cursor é uma IDE (baseada no VS Code) com um agente integrado capaz de **ler o seu código**, **editar arquivos**, **executar comandos no terminal** e **manter contexto do projeto** entre sessões. Essa combinação muda o jogo: em vez de colar trechos de código em uma janela de chat, você trabalha *dentro* do repositório, com o modelo enxergando a árvore de arquivos, dependências e convenções do time.

O erro mais comum de quem começa é tratar o Cursor como um ChatGPT embutido e pedir tudo de uma vez: *“Crie um microserviço completo com DDD, TDD, Spring Boot, testes, Docker e CI.”* Prompts massivos geram alucinação, perda de contexto e código inconsistente — especialmente em projetos Kotlin com exigências de arquitetura, resiliência e segurança.

A saída é estruturar o trabalho: **contexto persistente** (rules, indexação) + **prompts por fase** (cada saída alimenta a próxima). Foi assim que construí o **Wallet Service** — microserviço de carteira digital com CQRS, domínio puro, R2DBC e scan de CVEs — em sessões separadas, cada uma com objetivo claro.

### Três modos que você precisa conhecer

| Modo | Quando usar | Exemplo no projeto Wallet |
|------|-------------|---------------------------|
| **Ask** | Entender código, revisar rules, tirar dúvidas | *“Analise `fallback.mdc` — há erros conceituais?”* |
| **Plan** | Tarefas grandes ou ambíguas *antes* de codar | *“Inicialize o repositório GitHub”*, *“Analise gaps de segurança no AGENTS.md”* |
| **Agent** | Implementação com edição de arquivos e terminal | *“Implemente a Fase 2 — domínio Wallet sem Spring”* |

Use **Ask** para aprender, **Plan** para decidir o *como*, **Agent** para executar. Pular o Plan em tarefas complexas costuma gerar retrabalho.

**Dica:** abra uma sessão nova por fase. Contexto limpo + `@AGENTS.md` + artefato anterior costuma funcionar melhor do que uma conversa única de duas horas.

### Contexto persistente vs. prompt da sessão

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

**Contexto persistente** carrega regras que valem para todo o projeto. **Prompt da sessão** traz apenas o objetivo da fase atual (requisitos de negócio, artefato anterior). Separar os dois evita repetir stack, versões e proibições a cada mensagem — e reduz a chance do modelo “inventar” uma versão de biblioteca.

---

## 2. Rules e AGENTS.md: o estável vs. o efêmero

### Cursor Rules (`.cursor/rules/*.mdc`)

São arquivos Markdown com frontmatter YAML que o Cursor injeta automaticamente no contexto do agente. Três campos importam:

- **`alwaysApply: true`** — rule sempre ativa (ex.: arquitetura, domínio, TDD)
- **`globs`** — rule ativa só quando você edita arquivos matching (ex.: `gradle/**` para segurança de dependências)
- **`description`** — ajuda o agente a saber quando consultar a rule

No Wallet, cinco rules cobrem o ciclo de vida do código:

| Rule | Escopo | O que fixa |
|------|--------|------------|
| `arquiteture.mdc` | Sempre | Stack Kotlin/Spring WebFlux, camadas DDD, resiliência, erros, logging |
| `domain.mdc` | Sempre | Aggregates, VOs, Kotlin puro — proibição explícita de Spring/JPA no domínio |
| `tdd.mdc` | Sempre | Ciclo Red → Green → Refactor, Kotest com exemplos few-shot |
| `fallback.mdc` | Sempre | Matriz operação × integração (FAIL, ALTERNATIVE_ROUTE, TRUST_WALLET) |
| `security.mdc` | `gradle/**` | Política de CVE, Dependabot, onde corrigir versões |

### AGENTS.md — orquestrador da esteira

Enquanto as rules guardam **constraints estáveis**, o `AGENTS.md` descreve a **sequência de fases**, com input, output esperado, proibições e checklists. É a “Chain of Prompts” do projeto — substitui, na prática, um framework externo de agentes para desenvolvimento no Cursor.

Regra de ouro (literal do Wallet):

> *Não repetir constraints das rules nos prompts — injetar apenas contexto específico da tarefa.*

Ou seja: no prompt você diz *o que* construir agora; as rules já dizem *como* o projeto funciona.

Trecho típico da Fase 3 (TDD Red):

```markdown
### Proibido
- Código em `src/main/` (nenhuma implementação de produção)
- `@SpringBootTest` em testes de domínio
- Mocks de infraestrutura em testes puros de domínio
```

**Por onde começar:** uma rule `arquiteture.mdc` com stack e camadas + um `AGENTS.md` mínimo com 3–5 fases. Adicione `domain.mdc`, `tdd.mdc` e `security.mdc` conforme o projeto amadurece.

**Persona no AGENTS.md:** inclua no início de cada sessão a persona desejada (*“Arquiteto Staff Kotlin/DDD/TDD”*). Isso alinha tom e profundidade sem repetir instruções técnicas que já estão nas rules.

---

## 3. A esteira de cinco fases na prática

Cada fase produz um **artefato** que você cola (ou referencia com `@`) na fase seguinte. No Wallet, a esteira segue DDD + TDD + blindagem de produção.

```mermaid
flowchart LR
    F1[Fase1 Markdown] --> F2[Fase2 domain/]
    F2 --> F3[Fase3 test Red]
    F3 --> F4[Fase4 Green]
    F4 --> F5[Fase5 infra API]
    F5 --> Done[PR merge-ready]
```

| Fase | Objetivo | Prompt resumido | Artefato |
|------|----------|-----------------|----------|
| **1 — Fundação** | Bounded contexts, pacotes, CQRS | `@AGENTS.md` Inicie Wallet: 1 conta = 1 carteira, crédito/débito, saldo ≥ 0 | Markdown de arquitetura — **sem Kotlin** |
| **2 — Domínio** | Aggregate `Wallet`, VOs, ports | Crie classes puras; crédito/débito no agregado; sem Spring | `domain/` + interfaces de repositório |
| **3 — Red** | Testes que falham | `@tdd.mdc` Cenários: saldo zero, crédito, débito, saldo insuficiente, valor negativo | Apenas `src/test/` |
| **4 — Green + Refactor** | Implementação mínima | Mapeie cada asserção antes de codar; elimine duplicação | Domínio verde, funções curtas, VOs tipados |
| **5 — Blindagem** | API, persistência, resiliência | REST, R2DBC, optimistic lock, logs sem PII, scan CVE | Controllers, repos, Docker, CI |

**Commits por fase** ajudam a revisar o histórico: `docs(architecture): ...`, `feat(domain): ...`, `test(domain): red phase`, `feat(wallet-write): ...`. O AGENTS.md do Wallet documenta esse padrão (Conventional Commits).

### Prompt eficiente (Fase 3)

```
@.cursor/rules/tdd.mdc
Escreva testes unitários para o agregado Wallet.
Cenários obrigatórios:
- Criação com saldo zero
- Crédito com sucesso (incrementa saldo e gera transação)
- Débito com sucesso
- Débito com saldo insuficiente → InsufficientFundsException
- Crédito/débito com valor negativo → InvalidAmountException
Apenas src/test/ — proibido alterar src/main/.
```

### Prompt eficiente (Fase 5)

```
@AGENTS.md
Ative a Fase 5 — Blindagem.
Exponha crédito, débito e consultas via REST.
Persistência R2DBC com lock otimista (coluna version).
Valide payloads de entrada; logs sem PII.
Stack não bloqueante: coroutines + WebFlux.
```

### Debugging com agente — lição além do “gerar código”

Após crédito e débito via API, o saldo da wallet atualizava no PostgreSQL, mas a tabela `transactions` permanecia vazia — a API respondia 200 com o objeto de transação no body.

O agente, no modo Agent:

1. Subiu `docker compose` e reproduziu o fluxo com `curl`
2. Consultou o banco via `docker exec psql`
3. Rastreou `WalletRepositoryImpl.save()` até o Spring Data R2DBC
4. Identificou a causa: `save()` em entidade com UUID pré-atribuído executava **UPDATE silencioso** (0 linhas afetadas, sem erro)
5. Corrigiu com `insert()` explícito e `TransactionalOperator.executeAndAwait` para atomicidade

Esse ciclo — terminal + banco + leitura de código — é o que diferencia o Cursor de um chat isolado. O humano define o sintoma; o agente investiga e propõe patch verificável.

**Outros exemplos neste projeto:** correção de DTOs Jackson sem construtor padrão; parâmetros `walletId` ausentes no Swagger; alinhamento de rules conflitantes antes de gerar infraestrutura. Em todos os casos, `@arquivo` + descrição do erro foi mais eficiente do que reexplicar a stack inteira.

---

## 4. Recursos avançados, segurança e checklist

### @mentions, Plan Mode e indexação

- **`@AGENTS.md`**, **`@.cursor/rules/tdd.mdc`**, **`@Wallet.kt`** — focam o contexto na sessão sem repetir conteúdo inteiro no prompt
- **Plan Mode** — ideal para “analise gaps”, “inicialize GitHub”, “o que falta na Fase 5?” antes de tocar em arquivos
- **Indexador** — perguntas como *“onde as transações são persistidas?”* encontram `WalletRepositoryImpl` mesmo sem você saber o caminho exato

Integrações (GitHub Actions, MCP) e subagentes são evoluções naturais; para o primeiro projeto, rules + AGENTS.md + Agent já entregam a maior parte do valor.

**Hooks** (automações antes/depois de ações do agente) e **Agent Review** podem fechar o ciclo de qualidade em times maduros — mas exigem investimento inicial. Priorize rules e esteira antes de automatizar tudo.

### Segurança de dependências (SCA)

Alertas de CVE no IDE não bastam — é preciso orientar o **agente** a corrigir. A rule `security.mdc` define:

- Monitoramento: Dependabot (`.github/dependabot.yml`)
- Política: CVSS ≥ 7.0 bloqueia merge
- Onde corrigir: `gradle/libs.versions.toml`, overrides em `gradle.properties`
- Validação: `./gradlew clean build test` após bump

O checklist da Fase 5 no `AGENTS.md` inclui revisão de CVEs antes do merge. Assim, quando você pede *“corrija os CVEs nos build.gradle.kts”*, o agente já sabe o fluxo — não reinventa a cada sessão.

### Checklist: primeiro projeto com Cursor

1. Leia a [documentação oficial](https://cursor.com/docs)
2. Crie `.cursor/rules/arquiteture.mdc` (stack, camadas, proibições)
3. Crie `AGENTS.md` com esteira de fases (input/output/proibido por fase)
4. **Fase 1 sempre sem código** — só Markdown de arquitetura
5. **Uma fase por sessão**; cole o output anterior no próximo prompt
6. Rode `./gradlew test` entre as fases 3 e 5
7. Adicione `security.mdc` e Dependabot antes do primeiro merge

### Fechamento

O Cursor não remove a responsabilidade do desenvolvedor — **redistribui** entre definição de regras (rules), orquestração (AGENTS.md), execução (Agent) e validação (testes, scan, revisão humana). Quem investe nas rules cedo gasta menos tempo corrigindo alucinações depois. Quem divide o trabalho em fases entrega código de produção com fronteiras claras, mesmo em stacks exigentes como Kotlin + DDD + TDD.

Comece pequeno: uma rule de arquitetura, um AGENTS.md de três fases, um bounded context. Escale quando o padrão estiver estável.

---

## Referências

- [Cursor Docs](https://cursor.com/docs)
- [Cursor Rules — Tautorn](https://www.tautorn.com.br/blog/cursor-rules)
- [Awesome Cursor Rules](https://apidog.com/pt/blog/awesome-cursor-rules/)
- Case study completo: repositório [wallet](https://github.com/msoa/wallet) (AGENTS.md + `.cursor/rules/`)

---

*Extensão: ~1.800 palavras · Formato sugerido para publicação: 4 páginas A4 (fonte 11–12 pt) ou post Medium.*
