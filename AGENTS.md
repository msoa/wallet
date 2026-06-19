# Esteira de Desenvolvimento — Wallet Service

Orquestração da **Chain of Prompts** para desenvolvimento com DDD, TDD e blindagem de produção. Cada fase produz artefatos estruturados que servem de contexto para a próxima.

## Pré-requisitos automáticos (Cursor Rules)

Antes de qualquer fase, as rules abaixo já estão ativas:

| Rule | Escopo |
|------|--------|
| `.cursor/rules/arquiteture.mdc` | Stack, camadas, resiliência, erros, logging |
| `.cursor/rules/fallback.mdc` | Matriz de fallback por operação |
| `.cursor/rules/domain.mdc` | DDD tático, Kotlin puro no domínio |
| `.cursor/rules/tdd.mdc` | Ciclo Red → Green → Refactor, Kotest |
| `.cursor/rules/security.mdc` | SCA, CVEs, upgrades de dependências |

**Não repetir** constraints das rules nos prompts — injetar apenas contexto específico da tarefa.

---

## Persona (usar no início de cada sessão)

> Assuma a persona de um Arquiteto de Software Staff especializado em Kotlin, Spring Boot WebFlux, DDD e TDD. Priorize código de produção com resiliência para alto volume, modelagem rigorosa de domínio e gestão de vulnerabilidades em dependências (SCA).

---

## Fase 1 — Fundação (Contexto e Arquitetura)

### Input

- Descrição do problema de negócio (ex.: gestão de saldo e transações da wallet)
- Restrições conhecidas (integrações, SLAs, volume)

### Output esperado (Markdown — sem código Kotlin)

1. **Bounded Contexts** — nome, responsabilidade, linguagem ubíqua
2. **Árvore de pacotes** — módulos Gradle e pacotes por camada DDD
3. **Mapa de dependências** — quem pode depender de quem (domain não depende de nada externo)
4. **Operações CQRS** — commands vs queries por contexto

### Template de saída

```markdown
## Bounded Contexts
| Contexto | Responsabilidade | Aggregates principais |
|----------|------------------|----------------------|

## Árvore de pacotes
wallet/
├── domain/           # Kotlin puro
├── validation/       # Validators de entrada HTTP
├── core/
│   ├── feature/      # Application (use cases)
│   ├── provider/     # Infrastructure adapters
│   └── pipeline/
├── backend/          # Presentation
└── wallet-read/ / wallet-write/  # CQRS

## Dependências entre camadas
Presentation → Application → Domain ← Infrastructure (ports)

## Commands / Queries
| Operação | Tipo | Contexto |
|----------|------|----------|
```

### Proibido

- Código Kotlin de implementação
- Anotações Spring
- Testes

### Checklist antes de avançar

- [ ] Domain isolado de frameworks
- [ ] CQRS respeitado (read/write separados)
- [ ] Cada bounded context tem fronteira clara

---

## Fase 2 — Modelagem de Domínio (Tático)

### Input

- Saída completa da **Fase 1**

### Output esperado

- Classes em `domain/` — Entities, Value Objects, Aggregates, Domain Events
- Interfaces de repositório (ports) em `domain/.../port/`
- Exceções de domínio em `domain/.../exception/`
- Factories ou companion objects para agregados complexos

### Proibido

- Anotações Spring (`@Service`, `@Entity`, `@Table`, `@Component`)
- Coroutines, I/O, HTTP, JDBC/R2DBC
- Código em `src/test/`
- Implementações de infraestrutura

### Checklist antes de avançar

- [ ] Aggregates protegem invariantes internamente
- [ ] VOs imutáveis (`data class`, `value class` quando aplicável)
- [ ] Ports definidos como interfaces no domain
- [ ] Consultar `.cursor/rules/domain.mdc`

---

## Fase 3 — Contrato TDD (Red Phase)

### Input

- Saída completa da **Fase 2** (domínio + ports)

### Output esperado

- Apenas arquivos em `src/test/` (ou `domain/src/test/`)
- Testes **compiláveis e falhando** (Red) — cobrem regras de negócio do domínio
- Kotest `DescribeSpec` ou `FunSpec` com nomes descritivos em backticks

### Proibido

- Código em `src/main/` (nenhuma implementação de produção)
- `@SpringBootTest` em testes de domínio
- Mocks de infraestrutura em testes puros de domínio

### Checklist antes de avançar

- [ ] Cada regra de negócio crítica tem pelo menos um teste
- [ ] Testes falham pela razão correta (classe/método ainda não existe ou asserção não satisfeita)
- [ ] Consultar `.cursor/rules/tdd.mdc`

---

## Fase 4 — Implementação (Green + Refactor)

### Input

- Saída da **Fase 2** (domínio)
- Saída da **Fase 3** (testes falhos)

### Instrução CoT (obrigatória)

Antes de escrever código, mapear **cada asserção dos testes** para a mudança mínima necessária no domínio ou application layer.

### Output esperado — Green

- Implementação mínima em `domain/` e `core/feature/` para todos os testes passarem
- `./gradlew test` verde nos testes da feature

### Output esperado — Refactor (passo separado)

- Eliminar duplicação sem alterar comportamento
- Extrair VOs, strategies ou factories se necessário
- Funções curtas, `val` e coleções imutáveis

### Proibido

- Controllers, adapters de banco, circuit breakers (reservado para Fase 5)
- Otimização prematura ou caching

### Checklist antes de avançar

- [ ] Todos os testes da feature passam
- [ ] Domínio permanece livre de Spring
- [ ] Refactor não quebrou testes

---

## Fase 5 — Blindagem (Performance, Segurança, Resiliência)

### Input

- Código green da **Fase 4**

### Output esperado

- Controllers em `backend/`
- Adapters em `core/provider/` e repositórios
- Circuit breaker + retry (Resilience4j) conforme `.cursor/rules/arquiteture.mdc`
- Fallback handlers conforme `.cursor/rules/fallback.mdc`
- Validação de entrada em `validation/`
- Configuração de segurança (JWT, sanitização)
- Scan de dependências (OWASP Dependency-Check) conforme `.cursor/rules/security.mdc`
- Correção de CVEs HIGH/CRITICAL via `gradle/libs.versions.toml` ou constraints Gradle

### Checklist de blindagem (antes de merge)

- [ ] Circuit breaker configurado em integrações externas
- [ ] Retry apenas em operações idempotentes (GET, FIND)
- [ ] `ClientFailureException` nunca dispara fallback
- [ ] PII ausente de logs (`SENSITIVE_LOG_KEYS`)
- [ ] Queries parametrizadas (R2DBC) — sem concatenação SQL
- [ ] Concorrência otimista em writes (version column) quando aplicável
- [ ] `./gradlew clean build` passa
- [ ] `./gradlew lintKotlin` passa
- [ ] `./gradlew dependencyCheckAggregate --no-parallel --no-configuration-cache` sem CVE HIGH/CRITICAL (CVSS ≥ 7.0)
- [ ] Versões centralizadas em `gradle/libs.versions.toml` (sem pin ad-hoc em submódulos)
- [ ] `./gradlew test` verde após upgrades de dependências

---

## Fluxo resumido

```
Fase 1 (Markdown) → Fase 2 (domain/) → Fase 3 (test/ Red) → Fase 4 (main/ Green) → Fase 5 (infra + API)
```

Cada fase deve **colar a saída da fase anterior** no prompt como contexto estruturado. Não pular fases em features novas.

**Gate transversal (SCA):** qualquer PR que altere `gradle/**` ou `*.gradle.kts` deve passar `./gradlew dependencyCheckAggregate --no-parallel --no-configuration-cache` — ver `.cursor/rules/security.mdc`.

## Commits

Conventional Commits por fase quando possível:

- `docs(architecture): bounded contexts for {feature}`
- `feat(domain): {aggregate} model and ports`
- `test(domain): red phase for {feature}`
- `feat(core): green phase for {feature}`
- `feat(wallet-write): adapters and resilience for {feature}`
- `fix(deps): bump {lib} for CVE-{id}`
