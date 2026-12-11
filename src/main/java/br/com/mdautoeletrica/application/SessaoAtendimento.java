package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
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
 *
 * <p>Antes de chamar o LLM, recupera da base de conhecimento os documentos mais
 * relevantes para a mensagem do cliente e os injeta no prompt de sistema.</p>
 */
public final class SessaoAtendimento {

    private static final String MENSAGEM_FALLBACK = "Desculpe, não consegui responder agora.";
    private static final String PREFIXO_FALHA_OS = "Não foi possível abrir a OS: ";
    private static final int LIMITE_CONTEXTO_RAG = 4;
    private static final String CABECALHO_CONHECIMENTO = """

            Base de conhecimento da MD Auto Elétrica (priorize estas informações quando forem relevantes para a pergunta do cliente):""";

    private final LlmClient llmClient;
    private final AgendamentoService agendamentoService;
    private final BaseConhecimentoRepository baseConhecimento;
    private final ExtratorIntencaoAberturaOs extrator;
    private final Supplier<String> promptSistema;
    private final String telefoneRemetente;
    private final List<MensagemLlm> historico = new ArrayList<>();

    SessaoAtendimento(LlmClient llmClient, AgendamentoService agendamentoService,
                      BaseConhecimentoRepository baseConhecimento,
                      ExtratorIntencaoAberturaOs extrator, Supplier<String> promptSistema,
                      String telefoneRemetente) {
        this.llmClient = Objects.requireNonNull(llmClient, "llmClient não pode ser nulo");
        this.agendamentoService = Objects.requireNonNull(agendamentoService,
                "agendamentoService não pode ser nulo");
        this.baseConhecimento = Objects.requireNonNull(baseConhecimento,
                "baseConhecimento não pode ser nula");
        this.extrator = Objects.requireNonNull(extrator, "extrator não pode ser nulo");
        this.promptSistema = Objects.requireNonNull(promptSistema, "promptSistema não pode ser nulo");
        this.telefoneRemetente = telefoneRemetente == null || telefoneRemetente.isBlank()
                ? null
                : telefoneRemetente.strip();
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
            intencao = extrator.extrair(respostaLlm, telefoneRemetente);
        } catch (IllegalArgumentException e) {
            return finalizar(mensagem,
                    juntar(textoVisivel, PREFIXO_FALHA_OS + e.getMessage()),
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
            OrdemServico ordemServico = agendamentoService.agendar(
                    dados.comTelefone(telefoneRemetente));
            return finalizar(mensagem, juntar(textoVisivel, confirmacao(ordemServico)),
                    Optional.of(ordemServico));
        } catch (IllegalArgumentException e) {
            // A recusa do domínio invalida a confirmação gerada pelo LLM:
            // responde de forma determinística com o motivo real.
            return finalizar(mensagem,
                    PREFIXO_FALHA_OS + e.getMessage()
                            + " Me diga outro dia e horário que eu verifico a agenda.",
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
        mensagens.add(MensagemLlm.sistema(promptSistema.get() + contextoConhecimento(ultimaMensagem)));
        mensagens.addAll(historico);
        mensagens.add(MensagemLlm.usuario(ultimaMensagem));
        return List.copyOf(mensagens);
    }

    /**
     * Recupera os trechos da base de conhecimento mais relevantes para a
     * consulta e os formata como contexto adicional do prompt. Retorna vazio
     * quando nenhum documento é encontrado.
     */
    private String contextoConhecimento(String consulta) {
        List<DocumentoConhecimento> documentos =
                baseConhecimento.buscarRelevantes(consulta, LIMITE_CONTEXTO_RAG);
        if (documentos.isEmpty()) {
            return "";
        }
        StringBuilder contexto = new StringBuilder(CABECALHO_CONHECIMENTO);
        for (DocumentoConhecimento documento : documentos) {
            contexto.append("\n- ")
                    .append(documento.titulo())
                    .append(" (").append(documento.categoria()).append("): ")
                    .append(documento.conteudo());
        }
        return contexto.toString();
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
