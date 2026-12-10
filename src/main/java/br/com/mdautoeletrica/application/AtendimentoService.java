package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.HorarioComercial;
import br.com.mdautoeletrica.domain.Orcamento;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Serviço de orquestração do atendimento: cria sessões de conversa com o
 * contexto da MD Auto Elétrica (incluindo o protocolo de abertura de OS) e
 * conecta o {@link LlmClient} ao caso de uso {@link AgendamentoService}.
 * Não depende de Spring nem da API específica de nenhum provedor.
 */
public final class AtendimentoService {

    private static final String PROMPT_BASE = """
            Você é o assistente virtual da MD Auto Elétrica.
            Responda em português do Brasil, com tom descontraído e objetivo, em no máximo 4 linhas.
            Horário de funcionamento: segunda a sexta, das 08:00 às 12:00 e das 13:30 às 18:00.
            Atendimento de socorro tem taxa fixa de %s. Os valores podem variar entre Pix e Cartão.
            Nunca invente preços nem horários; pergunte ao cliente o que faltar.

            Quando o cliente confirmar o agendamento e você já tiver TODOS os dados abaixo,
            acrescente ao final da resposta o bloco exato:
            [ABRIR_OS]
            {"clienteNome": "...", "clienteContato": "...", "descricaoServico": "...", "tipoServico": "OFICINA" ou "SOCORRO", "formaPagamento": "PIX" ou "CARTAO", "valorPix": 0.00, "valorCartao": 0.00, "agendadoPara": "AAAA-MM-DDTHH:MM"}
            [/ABRIR_OS]
            O sistema valida o horário e calcula os totais com a taxa de socorro; não calcule totais.
            Se faltar qualquer dado, pergunte ao cliente e NÃO emita o bloco.
            """.formatted(String.format(Locale.of("pt", "BR"), "R$ %.2f", Orcamento.TAXA_SOCORRO));

    private final LlmClient llmClient;
    private final AgendamentoService agendamentoService;
    private final BaseConhecimentoRepository baseConhecimento;
    private final Clock clock;
    private final ExtratorIntencaoAberturaOs extrator;

    public AtendimentoService(LlmClient llmClient, AgendamentoService agendamentoService,
                              BaseConhecimentoRepository baseConhecimento, Clock clock) {
        this(llmClient, agendamentoService, baseConhecimento, clock,
                new ExtratorIntencaoAberturaOs());
    }

    AtendimentoService(LlmClient llmClient, AgendamentoService agendamentoService,
                       BaseConhecimentoRepository baseConhecimento, Clock clock,
                       ExtratorIntencaoAberturaOs extrator) {
        this.llmClient = Objects.requireNonNull(llmClient, "llmClient não pode ser nulo");
        this.agendamentoService = Objects.requireNonNull(agendamentoService,
                "agendamentoService não pode ser nulo");
        this.baseConhecimento = Objects.requireNonNull(baseConhecimento,
                "baseConhecimento não pode ser nula");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
        this.extrator = Objects.requireNonNull(extrator, "extrator não pode ser nulo");
    }

    /** Inicia uma nova sessão de conversa, com histórico próprio. */
    public SessaoAtendimento iniciarSessao() {
        return new SessaoAtendimento(llmClient, agendamentoService, baseConhecimento, extrator,
                this::promptSistema);
    }

    String promptSistema() {
        LocalDateTime agora = LocalDateTime.now(clock);
        String situacao = HorarioComercial.estaAberto(agora) ? "ABERTA" : "FECHADA";
        return PROMPT_BASE + "Situação atual: loja " + situacao
                + ". Data e hora atuais: " + agora.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " (America/Sao_Paulo).";
    }
}
