package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.OrdemServico;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Sessão de conversa com o assistente. Mantém o histórico local das mensagens
 * e, quando o LLM sinaliza a intenção estruturada de abertura de OS, delega
 * ao {@link AgendamentoService} a validação determinística e a persistência.
 */
public final class SessaoAtendimento {

    private static final String MENSAGEM_FALLBACK = "Desculpe, não consegui responder agora.";

    private final LlmClient llmClient;
    private final AgendamentoService agendamentoService;
    private final ExtratorIntencaoAberturaOs extrator;
    private final Supplier<String> promptSistema;
    private final List<MensagemLlm> historico = new ArrayList<>();

    SessaoAtendimento(LlmClient llmClient, AgendamentoService agendamentoService,
                      ExtratorIntencaoAberturaOs extrator, Supplier<String> promptSistema) {
        this.llmClient = Objects.requireNonNull(llmClient, "llmClient não pode ser nulo");
        this.agendamentoService = Objects.requireNonNull(agendamentoService,
                "agendamentoService não pode ser nulo");
        this.extrator = Objects.requireNonNull(extrator, "extrator não pode ser nulo");
        this.promptSistema = Objects.requireNonNull(promptSistema, "promptSistema não pode ser nulo");
    }

    /**
     * Envia a mensagem do cliente ao LLM e devolve a resposta, criando a OS
     * quando houver intenção válida. O histórico é atualizado ao final.
     */
    public RespostaAtendimento enviar(String mensagemCliente) {
        if (mensagemCliente == null || mensagemCliente.isBlank()) {
            throw new IllegalArgumentException("mensagemCliente não pode ser vazia");
        }
        String mensagem = mensagemCliente.trim();
        String respostaLlm = llmClient.gerarResposta(mensagensParaEnvio(mensagem));
        String textoVisivel = extrator.removerBloco(respostaLlm);

        Optional<DadosAgendamento> intencao;
        try {
            intencao = extrator.extrair(respostaLlm);
        } catch (IllegalArgumentException e) {
            return finalizar(mensagem,
                    juntar(textoVisivel, "Não foi possível abrir a OS: " + e.getMessage()),
                    Optional.empty());
        }

        if (intencao.isEmpty()) {
            return finalizar(mensagem, textoVisivel, Optional.empty());
        }

        return abrirOrdemServico(mensagem, textoVisivel, intencao.get());
    }

    private RespostaAtendimento abrirOrdemServico(String mensagem, String textoVisivel,
                                                  DadosAgendamento dados) {
        try {
            OrdemServico ordemServico = agendamentoService.agendar(dados);
            return finalizar(mensagem, juntar(textoVisivel, confirmacao(ordemServico)),
                    Optional.of(ordemServico));
        } catch (IllegalArgumentException e) {
            return finalizar(mensagem,
                    juntar(textoVisivel, "Não foi possível abrir a OS: " + e.getMessage()),
                    Optional.empty());
        }
    }

    private RespostaAtendimento finalizar(String mensagemUsuario, String resposta,
                                          Optional<OrdemServico> ordemServico) {
        String texto = resposta.isBlank() ? MENSAGEM_FALLBACK : resposta;
        historico.add(MensagemLlm.usuario(mensagemUsuario));
        historico.add(MensagemLlm.assistente(texto));
        return new RespostaAtendimento(texto, ordemServico);
    }

    private List<MensagemLlm> mensagensParaEnvio(String ultimaMensagem) {
        List<MensagemLlm> mensagens = new ArrayList<>(historico.size() + 2);
        mensagens.add(MensagemLlm.sistema(promptSistema.get()));
        mensagens.addAll(historico);
        mensagens.add(MensagemLlm.usuario(ultimaMensagem));
        return List.copyOf(mensagens);
    }

    private static String juntar(String texto, String nota) {
        return texto.isBlank() ? nota : texto + "\n" + nota;
    }

    private static String confirmacao(OrdemServico ordemServico) {
        return "OS %s aberta com sucesso! Total no Pix: %s | Total no Cartão: %s."
                .formatted(ordemServico.id(),
                        moeda(ordemServico.orcamento().totalPix()),
                        moeda(ordemServico.orcamento().totalCartao()));
    }

    private static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %.2f", valor);
    }
}
