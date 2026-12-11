# 01 — Arquitetura do Agente (MD Auto Elétrica)

## Visão em Camadas

```text
cli  ->  application  ->  domain  <-  infrastructure
```

- **`cli`**: canal de entrada e saída no terminal. Contém o `ChatCliRunner`, que implementa `CommandLineRunner` e expõe os comandos `/os`, `/rag <termo>` e `sair`/`exit`.
- **`application`**: casos de uso e portas. Orquestra atendimento, agendamento, consultas e RAG, sem depender de Spring ou de um provedor de LLM específico.
- **`domain`**: regras puras de negócio em Java 25, sem framework ou JDBC. Valida horário comercial, disponibilidade de agenda (capacidade e intervalo), orçamento, taxa de socorro e integridade da Ordem de Serviço.
- **`infrastructure`**: adaptadores técnicos — Groq via `RestClient`, envio SMTP via `JavaMailSender`, persistência SQLite (OS e base de conhecimento FTS5), seed inicial e configuração Spring.

## Principais tipos

| Camada | Tipos |
|---|---|
| `cli` | `ChatCliRunner` |
| `application` | `AtendimentoService`, `SessaoAtendimento`, `AgendamentoService`, `ConsultaOrdensServicoService`, `ConsultaBaseConhecimentoService`, `ExtratorIntencaoAberturaOs` |
| `application` (portas) | `LlmClient`, `OrdemServicoRepository`, `BaseConhecimentoRepository`, `EnviadorEmailOs` |
| `domain` | `HorarioComercial`, `RegrasAgendamento`, `DisponibilidadeAgenda`, `Cliente`, `EnderecoAtendimento`, `ItemSocorro`, `Orcamento`, `OrdemServico`, `TipoServico`, `FormaPagamento`, `StatusOrdemServico`, `DocumentoConhecimento` |
| `infrastructure` | `GroqLlmClient`, `GroqProperties`, `EnviadorEmailOsSmtp`, `EmailOsProperties`, `AgentConfiguration`, `SqliteOrdemServicoRepository`, `SqliteBaseConhecimentoRepository`, `BaseConhecimentoSeeder` |

## Fluxo de uma mensagem

1. O `ChatCliRunner` lê a mensagem do cliente.
2. `SessaoAtendimento` recupera os documentos mais relevantes da base de conhecimento (`buscarRelevantes`).
3. O prompt de sistema v2 é montado com a situação da loja, data/hora atuais (`Clock`) e o contexto RAG.
4. `LlmClient` (Groq) gera a resposta.
5. Se houver o bloco `[ABRIR_OS]`, `ExtratorIntencaoAberturaOs` faz o parsing determinístico do JSON.
6. O domínio valida horário comercial, disponibilidade da agenda (capacidade de 4 carros por horário e intervalo mínimo de 3 horas), endereço obrigatório no socorro (rua, número e CEP), tipo de serviço e taxa; o sistema calcula os totais com `BigDecimal`. Horário indisponível ou endereço ausente no socorro impede a persistência.
7. `AgendamentoService` persiste a Ordem de Serviço no SQLite.
8. Com o envio configurado, `AgendamentoService` aciona o `EnviadorEmailOs` (adaptador SMTP) para enviar a confirmação ao cliente. Falha ou configuração incompleta é registrada em log e não desfaz a OS.

## Roadmap

### Concluído

- **Etapa 1:** chat CLI no terminal + Groq + regras de horário e prompt.
- **Etapa 2:** Ordem de Serviço com validação no domínio e persistência SQLite.
- **Etapa 3:** base de conhecimento RAG com SQLite FTS5 e seed idempotente.
- **Etapa 4:** confirmação de OS por e-mail (SMTP opcional, com falha não bloqueante).
- **Etapa 5:** verificação de agenda antes de confirmar o horário (horário comercial, capacidade de 4 carros e intervalo mínimo de 3 horas), com resultado explícito e bloqueio da persistência.
- **Prompt v2:** identidade, endereço, escopo, segurança, tom, encaminhamento humano e parcelamento no cartão (até 5x sem juros).

### Próximas etapas

- **Integração com WhatsApp**, reutilizando os mesmos casos de uso da camada `application`.
