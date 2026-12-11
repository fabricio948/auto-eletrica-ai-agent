package br.com.mdautoeletrica.application;

/**
 * Evento de mensagem de texto recebida pelo webhook do WhatsApp.
 *
 * @param messageId identificador da mensagem no provedor (pode vir vazio)
 * @param remetente número de telefone de quem enviou
 * @param texto     conteúdo textual da mensagem
 */
public record EventoMensagemWhatsapp(String messageId, String remetente, String texto) {

    public EventoMensagemWhatsapp {
        messageId = messageId == null ? "" : messageId.strip();
        remetente = exigirTexto(remetente, "remetente");
        texto = exigirTexto(texto, "texto");
    }

    private static String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ser vazio");
        }
        return valor.strip();
    }
}
