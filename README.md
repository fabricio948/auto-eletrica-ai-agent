# MD Auto Elétrica AI Agent

Assistente virtual de atendimento da **MD Auto Elétrica**, oficina de elétrica automotiva, construído em **Java 25 + Spring Boot**. O agente conversa com o cliente no terminal, aplica regras de negócio determinísticas, consulta uma base de conhecimento com **RAG (SQLite FTS5)** e registra **Ordens de Serviço** em SQLite.

---

## Visão geral

O projeto combina um LLM para a conversa natural com regras determinísticas para tudo que não pode depender da criatividade do modelo:

- **Conversa** via Groq (API compatível com OpenAI, usando `RestClient`).
- **Horário comercial, orçamento e validação de OS** calculados no domínio, com `BigDecimal`.
- **Base de conhecimento** com busca textual FTS5 (ranking BM25) injetada no prompt como contexto.
- **Protocolo determinístico de abertura de OS**: o LLM emite um bloco `[ABRIR_OS]` com JSON e o sistema valida e persiste os dados.
- **Persistência local** de Ordens de Serviço e da base de conhecimento em SQLite.

---

## Stack

| Tecnologia | Uso |
|---|---|
| **Java 25** | Linguagem e runtime (`record`, `enum`, `switch` expressions, text blocks) |
| **Spring Boot 3.5** | Inicialização, DI, `CommandLineRunner`, `JdbcClient`, configuração |
| **Maven** | Build e execução de testes |
| **Groq + `RestClient`** | Geração de respostas pelo LLM (`/chat/completions`) |
| **SQLite + FTS5** | Persistência de OS e base de conhecimento com full-text search |
| **JUnit 5 + Mockito** | Testes unitários e de integração |
| **Docker / Dev Containers** | Ambiente de desenvolvimento reproduzível |

---

## Arquitetura

```text
cli  ->  application  ->  domain  <-  infrastructure
```

| Camada | Responsabilidade | Principais tipos |
|---|---|---|
| **`cli`** | Entrada e saída no terminal | `ChatCliRunner` (`CommandLineRunner`) |
| **`application`** | Casos de uso e portas (interfaces) | `AtendimentoService`, `SessaoAtendimento`, `AgendamentoService`, `ConsultaOrdensServicoService`, `ConsultaBaseConhecimentoService`, `LlmClient`, `OrdemServicoRepository`, `BaseConhecimentoRepository`, `ExtratorIntencaoAberturaOs` |
| **`domain`** | Regras puras de negócio, sem Spring/JDBC | `HorarioComercial`, `Orcamento`, `OrdemServico`, `TipoServico`, `FormaPagamento`, `StatusOrdemServico`, `DocumentoConhecimento` |
| **`infrastructure`** | Adaptadores técnicos | `GroqLlmClient`, `GroqProperties`, `AgentConfiguration`, `SqliteOrdemServicoRepository`, `SqliteBaseConhecimentoRepository`, `BaseConhecimentoSeeder` |

O domínio não conhece framework nem banco. A camada `application` depende apenas de `domain` e de suas próprias portas. A `infrastructure` implementa essas portas e é ligada ao Spring pela configuração.

### Fluxo do atendimento

1. O CLI lê a mensagem do cliente.
2. A sessão recupera da base de conhecimento os trechos mais relevantes para a mensagem.
3. O prompt de sistema (v2) é montado com data/hora atuais, situação da loja e contexto RAG.
4. O LLM gera a resposta.
5. Se houver bloco `[ABRIR_OS]`, o `ExtratorIntencaoAberturaOs` faz o parsing determinístico.
6. O domínio valida horário, tipo de serviço e taxas; o sistema calcula os totais.
7. A Ordem de Serviço é persistida no SQLite.

---

## Funcionalidades implementadas

- **Chat interativo no terminal** via `CommandLineRunner`, com histórico de conversa por sessão.
- **Prompt de atendimento v2**: identidade de assistente virtual, privacidade (nunca pedir senha, cartão, CPF ou dados sensíveis), endereço, contato humano, escopo de serviços, condução gradual e encaminhamento para humano com resumo estruturado.
- **Horário comercial determinístico**: segunda a sexta, `08:00–12:00` e `13:30–18:00`; fechado no almoço (`12:00–13:30`), após `18:00`, sábados e domingos. Quando fechado, o prompt informa quando a loja reabre.
- **Orçamento com `BigDecimal`**: valores Pix e Cartão, taxa de deslocamento/socorro de **R$ 50,00** apenas em atendimentos do tipo `SOCORRO`.
- **Regras de pagamento no atendimento**: Pix ou Cartão; no cartão de crédito, parcelamento em **até 5x sem juros**; acima de 5x há juros, com taxa de referência confirmada pela equipe/sistema.
- **Abertura de Ordem de Serviço** com validação determinística de horário e persistência em SQLite (`OS-0001`, `OS-0002`, ...).
- **Base de conhecimento RAG** em SQLite FTS5, com ranking BM25, sanitização da consulta e seed idempotente de 7 documentos (bateria, alternador, motor de partida, chicote/fusíveis, socorro, pagamento e horários).
- **Comando de diagnóstico `/rag`** para inspecionar no terminal o que a recuperação retorna.
- **Segurança e tom**: orientação para casos de cheiro de queimado/fumaça/faíscas, respostas curtas, limite de piadas e proibição de piadas em emergência/reclamação.
- **Tratamento de falha do LLM** sem encerrar o chat.

---

## Como configurar

### Pré-requisitos

- **Opção 1 — Dev Container**: Docker + VS Code com a extensão **Dev Containers** (o ambiente já traz Java 25 e Maven).
- **Opção 2 — Local**: JDK 25 e Maven 3.9+.

### Variáveis de ambiente

```bash
cp .env.example .env
# edite o .env e preencha GROQ_API_KEY
```

| Variável | Obrigatória | Descrição |
|---|---|---|
| `GROQ_API_KEY` | Sim | Chave da API da Groq |
| `GROQ_MODEL` | Não | Modelo de chat (padrão: `openai/gpt-oss-120b`) |
| `GROQ_BASE_URL` | Não | URL base da API (padrão: `https://api.groq.com/openai/v1`) |
| `GROQ_TEMPERATURE` | Não | Temperatura do modelo (padrão: `0.2`) |
| `GROQ_TIMEOUT` | Não | Timeout de conexão/leitura (padrão: `30s`) |
| `SQLITE_DB_PATH` | Não | Caminho do banco (padrão: `./data/md_auto_eletrica.db`) |

O arquivo `.env` **nunca deve ser versionado** — use o `.env.example` como referência.

> No Dev Container, abra o projeto e use **Reopen in Container**. O `docker-compose.yml` monta o workspace e a pasta `data/`.

---

## Como testar e executar

```bash
# Testes unitários e de integração
mvn test

# Executar o agente (chat interativo no terminal)
mvn spring-boot:run
```

Para carregar o `.env` no shell antes de rodar localmente:

```bash
set -a; source .env; set +a
mvn spring-boot:run
```

### Comandos do CLI

| Comando | Ação |
|---|---|
| `/os` | Lista as Ordens de Serviço registradas |
| `/rag <termo>` | Mostra os documentos recuperados da base de conhecimento para o termo |
| `sair` / `exit` | Encerra o atendimento |
| `Ctrl+D` | Encerra ao final da entrada padrão |

Exemplo:

```text
=== MD Auto Elétrica — Assistente Virtual ===
Você: /rag bateria
Documentos recuperados para "bateria":
  #1 [Serviços] Bateria: teste, carga e troca
    Testamos e trocamos baterias de carros e utilitários...

Você: /os
Nenhuma ordem de serviço registrada.

Você: sair
Atendimento encerrado. Até logo!
```

---

## Banco de dados

O banco SQLite é criado automaticamente no caminho definido por `SQLITE_DB_PATH`:

- `ordens_servico` — Ordens de Serviço persistidas.
- `base_conhecimento` + `base_conhecimento_fts` — documentos e índice FTS5.

O `BaseConhecimentoSeeder` popula os documentos iniciais apenas quando a base está vazia, de forma idempotente entre reinícios.

---

## Estrutura do projeto

```text
src/main/java/br/com/mdautoeletrica/
├── cli/                 # ChatCliRunner e comandos do terminal
├── application/         # Casos de uso e portas
├── domain/              # Regras de negócio puras
└── infrastructure/      # Groq, SQLite, FTS5, seed e configuração Spring
    ├── config/
    ├── groq/
    └── sqlite/
```

---

## Roadmap

### Concluído

- [x] Chat interativo no terminal com Groq (`RestClient`).
- [x] Regras determinísticas de horário comercial, orçamento e taxa de socorro.
- [x] Protocolo de abertura de OS com validação e persistência em SQLite.
- [x] Base de conhecimento RAG com SQLite FTS5 e seed idempotente.
- [x] Prompt de atendimento v2 e regras de parcelamento no cartão.

### Próximas etapas

- [ ] **Verificação de agenda** antes de confirmar o horário de um agendamento.
- [ ] **Envio de e-mail** de confirmação/relatório (enquanto não estiver ativo, o agente apenas registra o agendamento).
- [ ] **Integração com WhatsApp**, reutilizando os mesmos casos de uso da camada `application`.
