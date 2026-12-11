# MD Auto Elétrica AI Agent

Assistente virtual de atendimento da **MD Auto Elétrica**, oficina de elétrica automotiva, construído em **Java 25 + Spring Boot**. O agente conversa com o cliente no terminal, aplica regras de negócio determinísticas, consulta uma base de conhecimento com **RAG (SQLite FTS5)**, registra **Ordens de Serviço** em SQLite e envia a confirmação da OS por e-mail quando o envio está configurado.

---

## Visão geral

O projeto combina um LLM para a conversa natural com regras determinísticas para tudo que não pode depender da criatividade do modelo:

- **Conversa** via Groq (API compatível com OpenAI, usando `RestClient`).
- **Horário comercial, disponibilidade de agenda, orçamento e validação de OS** calculados no domínio, com `BigDecimal`.
- **Base de conhecimento** com busca textual FTS5 (ranking BM25) injetada no prompt como contexto.
- **Protocolo determinístico de abertura de OS**: o LLM emite um bloco `[ABRIR_OS]` com JSON e o sistema valida e persiste os dados.
- **Persistência local** de Ordens de Serviço e da base de conhecimento em SQLite.
- **Confirmação por e-mail** da OS via SMTP (`JavaMailSender`), opcional e configurável; falhas de envio nunca desfazem a OS.

---

## Stack

| Tecnologia | Uso |
|---|---|
| **Java 25** | Linguagem e runtime (`record`, `enum`, `switch` expressions, text blocks) |
| **Spring Boot 3.5** | Inicialização, DI, `CommandLineRunner`, `JdbcClient`, configuração |
| **Maven** | Build e execução de testes |
| **Groq + `RestClient`** | Geração de respostas pelo LLM (`/chat/completions`) |
| **SQLite + FTS5** | Persistência de OS e base de conhecimento com full-text search |
| **Spring Mail (SMTP)** | Envio opcional do e-mail de confirmação da OS |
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
| **`application`** | Casos de uso e portas (interfaces) | `AtendimentoService`, `SessaoAtendimento`, `AgendamentoService`, `ConsultaOrdensServicoService`, `ConsultaBaseConhecimentoService`, `LlmClient`, `OrdemServicoRepository`, `BaseConhecimentoRepository`, `EnviadorEmailOs`, `ExtratorIntencaoAberturaOs` |
| **`domain`** | Regras puras de negócio, sem Spring/JDBC | `HorarioComercial`, `RegrasAgendamento`, `DisponibilidadeAgenda`, `Cliente`, `Orcamento`, `OrdemServico`, `TipoServico`, `FormaPagamento`, `StatusOrdemServico`, `DocumentoConhecimento` |
| **`infrastructure`** | Adaptadores técnicos | `GroqLlmClient`, `GroqProperties`, `EnviadorEmailOsSmtp`, `EmailOsProperties`, `AgentConfiguration`, `SqliteOrdemServicoRepository`, `SqliteBaseConhecimentoRepository`, `BaseConhecimentoSeeder` |

O domínio não conhece framework nem banco. A camada `application` depende apenas de `domain` e de suas próprias portas. A `infrastructure` implementa essas portas e é ligada ao Spring pela configuração.

### Fluxo do atendimento

1. O CLI lê a mensagem do cliente.
2. A sessão recupera da base de conhecimento os trechos mais relevantes para a mensagem.
3. O prompt de sistema (v2) é montado com data/hora atuais, situação da loja e contexto RAG.
4. O LLM gera a resposta.
5. Se houver bloco `[ABRIR_OS]`, o `ExtratorIntencaoAberturaOs` faz o parsing determinístico.
6. O domínio valida o horário comercial, consulta a disponibilidade da agenda (capacidade de 4 carros por horário e intervalo mínimo de 3 horas), exige endereço completo no socorro (rua, número e CEP), o tipo de serviço e as taxas; o sistema calcula os totais. Horário indisponível ou endereço ausente no socorro impede a persistência.
7. A Ordem de Serviço é persistida no SQLite.
8. Se o envio de e-mail estiver configurado, o `EnviadorEmailOs` dispara a confirmação ao cliente; falha ou ausência de configuração apenas é registrada, sem desfazer a OS.

---

## Funcionalidades implementadas

- **Chat interativo no terminal** via `CommandLineRunner`, com histórico de conversa por sessão.
- **Prompt de atendimento v2**: identidade de assistente virtual, privacidade (nunca pedir senha, cartão, CPF ou dados sensíveis), endereço, contato humano, escopo de serviços, condução gradual e encaminhamento para humano com resumo estruturado. O prompt também recebe a lista dos próximos dias úteis (dia da semana + data), evitando que o modelo calcule datas erradas.
- **Horário comercial determinístico**: segunda a sexta, `08:00–12:00` e `13:30–18:00`; fechado no almoço (`12:00–13:30`), após `18:00`, sábados e domingos. Quando fechado, o prompt informa quando a loja reabre.
- **Orçamento com `BigDecimal`**: valores Pix e Cartão, taxa de deslocamento/socorro de **R$ 50,00** apenas em atendimentos do tipo `SOCORRO`.
- **Regras de pagamento no atendimento**: Pix é **à vista e sem juros**; no cartão de crédito, parcelamento em **até 5x sem juros**; acima de 5x há juros, com taxa de referência confirmada pela equipe/sistema.
- **Valores de referência no socorro (rua)**: bateria nova R$ 500,00, motor de partida novo R$ 1.200,00, alternador novo R$ 1.000,00 e correias novas R$ 110,00, sempre acrescidos da taxa de deslocamento de R$ 50,00; troca de parafuso ou suporte soma R$ 120,00. São referências sujeitas à confirmação conforme veículo/peça.
- **Abertura de Ordem de Serviço** com validação determinística de horário e persistência em SQLite (`OS-0001`, `OS-0002`, ...).
- **Verificação de agenda antes de confirmar o horário**: consulta as OS ativas e só persiste o agendamento dentro do expediente, com no máximo **4 carros por horário** e **intervalo mínimo de 3 horas** entre agendamentos ativos. A verificação retorna um resultado explícito (disponível ou motivo) e a recusa impede a criação da OS; nesse caso, a confirmação gerada pelo modelo é descartada e o cliente recebe o motivo real com pedido de novo horário.
- **Endereço no socorro**: em `SOCORRO`, a OS exige **Rua, Número e CEP** (Ponto de referência é opcional) e o endereço aparece no e-mail de confirmação e no `/os`. Em `OFICINA`, o endereço não é pedido; a oficina não busca o veículo (não faz guincho/reboque) e não indica guincho.
- **Peças e cancelamento**: na rua trabalhamos apenas com peça nova; peça usada ou reparo tem valor de referência da metade do novo e depende de disponibilidade/avaliação na oficina. Troca de parafuso ou periférico é avaliada e cobrada pelo profissional no local. Cancelamento na `OFICINA` até 3 horas antes; no `SOCORRO`, prazo de chegada de até 1h30 e cancelamento até 30 minutos antes do prazo final (após esse limite, taxa de deslocamento de R$ 50,00).
- **Confirmação da OS por e-mail** (SMTP) com dados do cliente, veículo, agendamento, endereço de socorro e resumo financeiro condicional. O e-mail mostra apenas a forma de pagamento escolhida e, sem valor fechado, exibe “a definir após avaliação na oficina” em vez de `R$ 0,00`, além dos avisos de peças e cancelamento. O envio é opcional (`EMAIL_OS_HABILITADO`) e nunca impede a abertura da OS: falhas ou configuração incompleta são registradas em log e a OS permanece criada.
- **Base de conhecimento RAG** em SQLite FTS5, com ranking BM25, sanitização da consulta e seed idempotente de 7 documentos (bateria, alternador, motor de partida, chicote/fusíveis, socorro, pagamento e horários).
- **Comando de diagnóstico `/rag`** para inspecionar no terminal o que a recuperação retorna.
- **Segurança e tom**: orientação para casos de cheiro de queimado/fumaça/faíscas, respostas curtas, limite de piadas e proibição de piadas em emergência/reclamação.
- **Tratamento de falha do LLM** sem encerrar o chat.

---

## Valores de referência — socorro na rua

| Item | Valor de referência (peça nova) |
|---|---|
| Bateria | R$ 500,00 |
| Motor de partida | R$ 1.200,00 |
| Alternador | R$ 1.000,00 |
| Correias | R$ 110,00 |

- Taxa de deslocamento: **R$ 50,00** em todo atendimento `SOCORRO`.
- Troca de parafuso ou suporte: **+ R$ 120,00**.
- Valores de referência, sujeitos à confirmação conforme veículo/peça.
- **Pix**: à vista, sem juros. **Cartão**: até 5x sem juros; acima de 5x com juros (taxa confirmada pela equipe).

O agente envia no bloco de abertura apenas o valor base do serviço e o indicador de troca de parafuso/suporte; o sistema soma a taxa de deslocamento e o acréscimo e calcula os totais.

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
| `EMAIL_OS_HABILITADO` | Não | Liga/desliga o envio da confirmação da OS (padrão: `false`) |
| `EMAIL_OS_REMETENTE` | Não* | E-mail de origem das mensagens |
| `EMAIL_OS_HOST` | Não* | Host SMTP |
| `EMAIL_OS_PORTA` | Não | Porta SMTP (padrão: `587`) |
| `EMAIL_OS_USUARIO` | Não | Usuário de autenticação SMTP (opcional em relays sem auth) |
| `EMAIL_OS_SENHA` | Não | Senha de autenticação SMTP |
| `EMAIL_OS_STARTTLS` | Não | Habilita STARTTLS (padrão: `true`) |

\* Obrigatórias apenas quando `EMAIL_OS_HABILITADO=true`; sem elas o envio é tratado como desabilitado.

O arquivo `.env` **nunca deve ser versionado** — use o `.env.example` como referência.

> No Dev Container, abra o projeto e use **Reopen in Container**. O `docker-compose.yml` monta o workspace e a pasta `data/`.

### Envio de e-mail (SMTP)

O envio da confirmação da OS é opcional. Com `EMAIL_OS_HABILITADO=false` (padrão) ou configuração incompleta (host/remetente vazios), a OS é criada normalmente e o log registra `Confirmação por e-mail desabilitada`. Se o SMTP falhar, a OS também permanece criada e a falha é registrada em log.

**Gmail (apenas para testes):**

1. Ative a verificação em duas etapas na conta.
2. Gere uma senha de app em `myaccount.google.com/apppasswords`.
3. Use `EMAIL_OS_HOST=smtp.gmail.com`, `EMAIL_OS_PORTA=587`, `EMAIL_OS_STARTTLS=true`, `EMAIL_OS_USUARIO`/`EMAIL_OS_REMETENTE` iguais ao Gmail e `EMAIL_OS_SENHA` com os 16 caracteres da senha de app, sem espaços.

> A senha normal da conta não funciona no SMTP (`535-5.7.8 Username and Password not accepted`). Contas Gmail têm limite diário de envio (~500/dia) e não são indicadas para produção — nesse caso use um provedor transacional (SES, SendGrid, Mailgun, Resend etc.) ou Workspace com domínio próprio, ajustando apenas as variáveis `EMAIL_OS_*`.

**Mailpit (sandbox local, sem enviar e-mail real):**

```bash
docker run -d --name mailpit -p 1025:1025 -p 8025:8025 axllent/mailpit
```

Configure `EMAIL_OS_HOST=localhost`, `EMAIL_OS_PORTA=1025`, `EMAIL_OS_STARTTLS=false`, usuário/senha vazios e um remetente qualquer; as mensagens aparecem em `http://localhost:8025`.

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

### Reiniciar do zero (banco e chat)

Pare a aplicação (`sair`, `Ctrl+C` ou `Ctrl+D`) e execute:

```bash
# Apaga o banco SQLite e os arquivos auxiliares do WAL
rm -f data/md_auto_eletrica.db data/md_auto_eletrica.db-shm data/md_auto_eletrica.db-wal

# Recarrega as variáveis e sobe a aplicação novamente
set -a; source .env; set +a
mvn spring-boot:run
```

O chat sempre começa vazio (o histórico fica apenas em memória). Apagar o banco também zera as OS e força o seed da base de conhecimento na próxima execução. Se você customizou `SQLITE_DB_PATH`, use o caminho correspondente no `rm`.

### Comandos do CLI

| Comando | Ação |
|---|---|
| `/os` | Lista as Ordens de Serviço registradas (com endereço nos atendimentos de socorro) |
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
└── infrastructure/      # Groq, e-mail SMTP, SQLite, FTS5, seed e configuração Spring
    ├── config/
    ├── email/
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
- [x] Envio de e-mail de confirmação da OS via SMTP (`EnviadorEmailOs`), opcional e resiliente a falhas.
- [x] Verificação de agenda antes de confirmar o horário de um agendamento (horário comercial, capacidade de 4 carros e intervalo mínimo de 3 horas).

### Próximas etapas

- [ ] **Integração com WhatsApp**, reutilizando os mesmos casos de uso da camada `application`.
