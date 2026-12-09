# 03 — Separação entre Prompt e Regras Determinísticas

## Por que não colocar tudo no prompt?
- Prompts gigantes aumentam custo/latência e fazem o LLM errar contas ou inventar status.

## Divisão de Responsabilidades
1. **`system-prompt.md`**: Identidade da MD Auto Elétrica, tom descontraído em até 4 linhas, lista numerada em etapas, bloqueio de dados sensíveis, taxa fixa de socorro (R$ 50,00) e protocolo de encaminhamento humano.
2. **Código Java (`domain`)**: Verificação real de horário comercial (seg-sex 08:00–12:00 e 13:30–18:00), área de cobertura e cálculo financeiro com `BigDecimal`.
3. **SQLite (Fase 2+)**: Catálogo de serviços, preços Pix/Cartão, clientes, ordens de serviço e conhecimento técnico.
