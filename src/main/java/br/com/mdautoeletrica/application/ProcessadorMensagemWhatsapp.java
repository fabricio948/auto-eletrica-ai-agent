package br.com.mdautoeletrica.application;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Processa mensagens de texto recebidas do WhatsApp: garante deduplicação por
 * {@code messageId}, recupera a sessão do remetente, executa o atendimento e
 * envia a resposta pela porta {@link EnviadorMensagemWhatsapp}.
 */
public final class ProcessadorMensagemWhatsapp {

    private static final Logger LOG = LoggerFactory.getLogger(ProcessadorMensagemWhatsapp.class);

    private final GerenciadorSessoesAtendimento sessoes;
    private final EnviadorMensagemWhatsapp enviador;
    private final Set<String> mensagensProcessadas = ConcurrentHashMap.newKeySet();

    public ProcessadorMensagemWhatsapp(GerenciadorSessoesAtendimento sessoes,
                                       EnviadorMensagemWhatsapp enviador) {
        this.sessoes = Objects.requireNonNull(sessoes, "sessoes não podem ser nulas");
        this.enviador = Objects.requireNonNull(enviador, "enviador não pode ser nulo");
    }

    /**
     * Processa um evento de mensagem. Reenvios com o mesmo {@code messageId}
     * são ignorados. Falhas do LLM ou de envio são registradas sem derrubar o
     * webhook.
     */
    public void processar(EventoMensagemWhatsapp evento) {
        Objects.requireNonNull(evento, "evento não pode ser nulo");
        if (!evento.messageId().isBlank() && !mensagensProcessadas.add(evento.messageId())) {
            LOG.info("Mensagem {} já processada; ignorando reenvio.", evento.messageId());
            return;
        }

        RespostaAtendimento resposta;
        try {
            resposta = sessoes.obterOuCriar(evento.remetente()).enviar(evento.texto());
        } catch (LlmClientException e) {
            LOG.warn("Falha do LLM ao atender {}: {}", evento.remetente(), e.getMessage());
            enviar(evento.remetente(),
                    "Não consegui responder agora. Tente novamente em instantes.");
            return;
        }
        enviar(evento.remetente(), resposta.texto());
    }

    private void enviar(String destinatario, String texto) {
        try {
            enviador.enviarTexto(destinatario, texto);
        } catch (RuntimeException e) {
            LOG.warn("Falha ao enviar resposta via WhatsApp para {}; mensagem processada.",
                    destinatario, e);
        }
    }
}
