# 01 — Arquitetura do Agente (MD Auto Elétrica)

## Visão em Camadas
- **`cli` / `api`**: Canais de entrada e saída (Fase 1: Terminal CLI; Fase 4: Webhook WhatsApp).
- **`domain`**: Regras puras de negócio, `record`, `enum` e serviços determinísticos (horário de funcionamento, cálculo Pix vs. Cartão, área de cobertura de socorro). Sem dependência de framework.
- **`application`**: Casos de uso e portas (`interface`) como `LlmClient`, `KnowledgeRepository` e `EmailNotifier`.
- **`infrastructure`**: Implementações técnicas (Groq via `RestClient`, SQLite/RAG, envio de e-mail, configurações Spring).

## Roadmap
1. **Fase 1:** Chat CLI no terminal + Groq + regras de horário e prompt enxuto.
2. **Fase 2:** SQLite para base de conhecimento (RAG), catálogo de serviços e preços (Pix vs. Cartão).
3. **Fase 3:** Cadastro/login de cliente, agendamento com ID de Ordem de Serviço e envio de e-mail de confirmação/relatório.
4. **Fase 4:** Integração com WhatsApp reutilizando o mesmo `AgentOrchestratorService`.
