# 03 — Separação entre Prompt e Regras Determinísticas

## Por que não colocar tudo no prompt?

- Prompts gigantes aumentam custo/latência e fazem o LLM errar contas ou inventar status.
- Regras que envolvem dinheiro, horário ou persistência devem ser determinísticas e testáveis.

## Divisão de Responsabilidades

1. **Prompt v2 (`application/AtendimentoService`)**: identidade de assistente virtual, privacidade (nunca pedir senha/cartão/CPF), endereço e contato humano, escopo de serviços, horário de funcionamento, condução gradual, política de socorro, segurança, tom e encaminhamento humano com resumo estruturado. O prompt recebe a data/hora atuais, a situação da loja via `Clock` e a lista dos próximos dias úteis (dia da semana + data), para o modelo não calcular datas por conta própria.
2. **Código Java (`domain`)**: verificação real de horário comercial (seg–sex `08:00–12:00` e `13:30–18:00`, fechado no almoço e após as 18:00), disponibilidade de agenda (capacidade de 4 carros por horário e intervalo mínimo de 3 horas, retornando disponível ou o motivo), validação da Ordem de Serviço, cálculo de totais com `BigDecimal` e taxa de deslocamento/socorro de **R$ 50,00** apenas para `TipoServico.SOCORRO`.
3. **Protocolo determinístico de OS (`application`)**: o LLM emite o bloco `[ABRIR_OS]` com JSON; `ExtratorIntencaoAberturaOs` faz o parsing, o caso de uso consulta a agenda e o domínio valida. O sistema calcula os totais e horário indisponível impede a persistência. O modelo nunca calcula valores nem inventa preços, prazos ou disponibilidade.
4. **SQLite (`infrastructure`)**: Ordens de Serviço e base de conhecimento RAG com FTS5. O seed de conhecimento é idempotente (só popula com a base vazia) e a consulta do cliente é sanitizada antes do `MATCH`.
5. **Confirmação por e-mail (`application`/`infrastructure`)**: após persistir a OS, o caso de uso aciona a porta `EnviadorEmailOs` quando o envio está habilitado e configurado. A falha no envio é registrada em log e nunca desfaz nem impede a OS. O prompt informa ao modelo se a confirmação por e-mail está ativa, para não prometer envio inexistente.

## Agenda

- A verificação de disponibilidade é determinística e roda **antes** de persistir a OS.
- Horário comercial: seg–sex `08:00–12:00` e `13:30–18:00`.
- Capacidade: até **4 carros ativos** no mesmo horário.
- Intervalo mínimo: **3 horas** entre horários distintos; o mesmo horário pode receber até 4 carros.
- O resultado é explícito (`DisponibilidadeAgenda`): disponível ou motivo da indisponibilidade.
- O prompt recebe a lista determinística dos próximos dias úteis (dia da semana + data), evitando erros de cálculo do modelo.
- A recusa impede a criação da OS; o prompt orienta o modelo a informar o motivo e sugerir horários alternativos válidos.
- Quando o domínio recusa o agendamento, a confirmação prematura do LLM é descartada e o cliente recebe uma mensagem determinística com o motivo real.

## Endereço e regras de atendimento

- `SOCORRO`: **Rua, Número e CEP** são obrigatórios; Ponto de referência é opcional. Sem esses dados, a OS não é aberta.
- `OFICINA`: não pedir endereço do cliente; se o veículo não se movimentar, a oficina **não busca o veículo (não faz guincho/reboque) e não indica guincho**.
- Peças: na rua trabalhamos apenas com **peça nova**; usada ou reparo tem valor de referência da metade do novo e depende de disponibilidade/avaliação na oficina. Parafuso ou periférico é avaliado e cobrado pelo profissional no local.
- Cancelamento: na `OFICINA`, até **3 horas antes**; no `SOCORRO`, chegada de até **1h30** e cancelamento até **30 minutos antes** do prazo final de chegada; após esse limite, taxa de deslocamento de **R$ 50,00**.
- O endereço de atendimento aparece no e-mail de confirmação e no comando `/os`.

## Valores de referência — socorro na rua

- Bateria nova: **R$ 500,00**.
- Motor de partida novo: **R$ 1.200,00**.
- Alternador novo: **R$ 1.000,00**.
- Correias novas: **R$ 110,00**.
- Taxa de deslocamento: **R$ 50,00** em todo atendimento `SOCORRO`.
- Troca de parafuso ou suporte: **+ R$ 120,00**.
- São valores de referência, sujeitos à confirmação conforme veículo/peça; o agente não inventa valores fora dos definidos.
- No bloco `[ABRIR_OS]`, `valorPix`/`valorCartao` trazem apenas o valor base do serviço; o indicador `acrescimoParafusoSuporte` sinaliza a troca de parafuso/suporte. O sistema soma a taxa de deslocamento e o acréscimo.

## E-mail de confirmação

- Inclui o endereço de atendimento no `SOCORRO` e os avisos de peças e cancelamento.
- Mostra apenas a forma de pagamento escolhida (`PIX` ou `CARTAO`), sem misturar linhas.
- Sem valor fechado (ex.: oficina), exibe “valor a definir após avaliação na oficina” e nunca `R$ 0,00`.
- Com valor: detalha valor do serviço, taxa de deslocamento (se `SOCORRO`), acréscimo de parafuso/suporte (se aplicável) e o total da forma escolhida.
- No Pix, indica “à vista, sem juros”; no Cartão, informa a condição de parcelamento/juros.

## Pagamento

- Pix é **à vista e sem juros**.
- Cartão de crédito: **até 5x sem juros**; acima de 5x há juros, com taxa de referência (24%) sempre confirmada pela equipe/sistema.
- O LLM não define valores fechados de peças/serviços; apenas o sistema calcula os totais da OS.
