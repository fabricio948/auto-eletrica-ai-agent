package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.HorarioComercial;
import br.com.mdautoeletrica.domain.Orcamento;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * Caso de uso inicial de atendimento: enriquece o prompt com as regras
 * determinísticas do domínio (horário comercial e taxa de socorro) e delega
 * a geração da resposta à porta {@link LlmClient}.
 * Não depende de Spring nem de provedor de LLM.
 */
public final class AtendimentoService {

    private static final String PROMPT_SISTEMA_BASE = """
            Você é o assistente virtual da MD Auto Elétrica.
            Responda em português do Brasil, com tom descontraído e objetivo, em no máximo 4 linhas.
            Nunca invente preços; o orçamento é confirmado pela equipe.
            Atendimento de socorro tem taxa fixa de %s. Os valores podem variar entre Pix e Cartão.
            """.formatted(String.format(Locale.of("pt", "BR"), "R$ %.2f", Orcamento.TAXA_SOCORRO));

    private final LlmClient llmClient;
    private final Clock clock;

    public AtendimentoService(LlmClient llmClient, Clock clock) {
        this.llmClient = Objects.requireNonNull(llmClient, "llmClient não pode ser nulo");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
    }

    /**
     * Responde à mensagem do cliente com o contexto atual de funcionamento.
     *
     * @param mensagemCliente mensagem enviada pelo cliente
     * @return resposta gerada pelo assistente
     */
    public String responder(String mensagemCliente) {
        if (mensagemCliente == null || mensagemCliente.isBlank()) {
            throw new IllegalArgumentException("mensagemCliente não pode ser vazia");
        }
        return llmClient.gerarResposta(promptSistema(), mensagemCliente);
    }

    private String promptSistema() {
        LocalDateTime agora = LocalDateTime.now(clock);
        String situacao = HorarioComercial.estaAberto(agora)
                ? "A loja está ABERTA neste momento (seg-sex, 08h-12h e 13h30-18h)."
                : "A loja está FECHADA neste momento (seg-sex, 08h-12h e 13h30-18h).";
        return PROMPT_SISTEMA_BASE + situacao;
    }
}
