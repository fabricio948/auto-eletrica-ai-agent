# 01 — Arquitetura do Agente (MD Auto Elétrica)

## Visão em Camadas

```text
web  ->  application  ->  domain  <-  infrastructure
```

- **`web`**: canal HTTP. Contém o `WhatsappWebhookController` (validação `GET` e recebimento `POST`), o `WhatsappWebhookParser` (filtra eventos de texto e loops do número comercial) e o tratamento padronizado de erros em JSON.
- **`application`**: casos de uso e portas. Orquestra atendimento, agendamento, consultas e RAG, sem depender de Spring ou de um provedor de LLM específico.
- **`domain`**: regras puras de negócio em Java 25, sem framework ou JDBC. Valida horário comercial, disponibilidade de agenda (capacidade e intervalo), orçamento, taxa de socorro e integridade da Ordem de Serviço.
- **`infrastructure`**: adaptadores técnicos — Groq e WhatsApp Cloud API via `RestClient`, envio SMTP via `JavaMailSender`, persistência SQLite (OS e base de conhecimento FTS5), seed inicial e configuração Spring.

## Principais tipos

| Camada | Tipos |
|---|---|
| `web` | `WhatsappWebhookController`, `WhatsappWebhookParser`, `ApiExceptionHandler`, `ErroResposta` |
| `application` | `AtendimentoService`, `SessaoAtendimento`, `GerenciadorSessoesAtendimento`, `ProcessadorMensagemWhatsapp`, `EventoMensagemWhatsapp`, `AgendamentoService`, `ConsultaOrdensServicoService`, `ConsultaBaseConhecimentoService`, `ExtratorIntencaoAberturaOs`, `DadosAgendamento` |
| `application` (portas) | `LlmClient`, `EnviadorMensagemWhatsapp`, `OrdemServicoRepository`, `BaseConhecimentoRepository`, `EnviadorEmailOs` |
| `domain` | `HorarioComercial`, `RegrasAgendamento`, `DisponibilidadeAgenda`, `Cliente`, `EnderecoAtendimento`, `ItemSocorro`, `Orcamento`, `OrdemServico`, `TipoServico`, `FormaPagamento`, `StatusOrdemServico`, `DocumentoConhecimento` |
| `infrastructure` | `GroqLlmClient`, `GroqProperties`, `WhatsappCloudApiClient`, `WhatsappProperties`, `EnviadorEmailOsSmtp`, `EmailOsProperties`, `AgentConfiguration`, `SqliteOrdemServicoRepository`, `SqliteBaseConhecimentoRepository`, `BaseConhecimentoSeeder` |

## Fluxo de uma mensagem

1. O `GET /api/webhooks/whatsapp` valida o `hub.verify_token`; o `POST` recebe o payload da Meta.
2. O `WhatsappWebhookParser` extrai apenas mensagens de texto, ignorando status, mídia e mensagens do próprio número comercial; o `ProcessadorMensagemWhatsapp` descarta reenvios pelo `messageId`.
3. O `GerenciadorSessoesAtendimento` recupera (ou cria) a sessão isolada pelo telefone do remetente.
4. `SessaoAtendimento` recupera os documentos mais relevantes da base de conhecimento (`buscarRelevantes`).
5. O prompt de sistema v2 é montado com a situação da loja, data/hora atuais (`Clock`) e o contexto RAG.
6. `LlmClient` (Groq) gera a resposta.
7. Se houver o bloco `[ABRIR_OS]`, `ExtratorIntencaoAberturaOs` faz o parsing determinístico do JSON.
8. O domínio valida horário comercial, disponibilidade da agenda (capacidade de 4 carros por horário e intervalo mínimo de 3 horas), endereço obrigatório no socorro (rua, número e CEP), tipo de serviço e taxa; o sistema calcula os totais com `BigDecimal`. Horário indisponível ou endereço ausente no socorro impede a persistência.
9. `AgendamentoService` persiste a Ordem de Serviço no SQLite.
10. Com o envio configurado, `AgendamentoService` aciona o `EnviadorEmailOs` (adaptador SMTP) para enviar a confirmação ao cliente. Falha ou configuração incompleta é registrada em log e não desfaz a OS.
11. O `EnviadorMensagemWhatsapp` (adaptador `WhatsappCloudApiClient`) envia a resposta pela Cloud API; quando `WHATSAPP_TEST_REFERENCE_PHONE` está preenchido, os envios são redirecionados para o número de teste.

## Roadmap

### Concluído

- **Etapa 1:** chat CLI no terminal + Groq + regras de horário e prompt.
- **Etapa 2:** Ordem de Serviço com validação no domínio e persistência SQLite.
- **Etapa 3:** base de conhecimento RAG com SQLite FTS5 e seed idempotente.
- **Etapa 4:** confirmação de OS por e-mail (SMTP opcional, com falha não bloqueante).
- **Etapa 5:** verificação de agenda antes de confirmar o horário (horário comercial, capacidade de 4 carros e intervalo mínimo de 3 horas), com resultado explícito e bloqueio da persistência.
- **Etapa 6:** API HTTP com webhook do WhatsApp Cloud API (validação do token, filtros, idempotência por `messageId` e envio de respostas via `RestClient`), substituindo o CLI.
- **Prompt v2:** identidade, endereço, escopo, segurança, tom, encaminhamento humano e parcelamento no cartão (até 5x sem juros).

### Próximas etapas

- Assinatura `X-Hub-Signature-256` do webhook e observabilidade de produção.
- Persistir sessões e `messageId` processados para idempotência entre reinícios.
