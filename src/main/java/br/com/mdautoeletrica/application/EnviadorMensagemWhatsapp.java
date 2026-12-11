package br.com.mdautoeletrica.application;

/**
 * Porta de envio de mensagens de texto pelo WhatsApp.
 * A implementação concreta fica em {@code infrastructure} e decide como
 * falar com a API do provedor e quando o envio está configurado.
 */
public interface EnviadorMensagemWhatsapp {

    /**
     * Envia um texto para o número informado.
     *
     * @param destinatario número do destinatário no formato do provedor
     * @param texto        conteúdo da mensagem
     */
    void enviarTexto(String destinatario, String texto);
}
