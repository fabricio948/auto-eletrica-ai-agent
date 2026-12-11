package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.EnviadorMensagemWhatsapp;
import java.util.ArrayList;
import java.util.List;

/**
 * Enviador de WhatsApp em memória para testes: registra as mensagens enviadas
 * e permite simular falha de envio.
 */
public final class EnviadorMensagemWhatsappFake implements EnviadorMensagemWhatsapp {

    public record Envio(String destinatario, String texto) {
    }

    private final RuntimeException falha;
    private final List<Envio> envios = new ArrayList<>();

    public EnviadorMensagemWhatsappFake() {
        this(null);
    }

    private EnviadorMensagemWhatsappFake(RuntimeException falha) {
        this.falha = falha;
    }

    public static EnviadorMensagemWhatsappFake comFalha() {
        return new EnviadorMensagemWhatsappFake(
                new IllegalStateException("WhatsApp Cloud API indisponível"));
    }

    @Override
    public void enviarTexto(String destinatario, String texto) {
        if (falha != null) {
            throw falha;
        }
        envios.add(new Envio(destinatario, texto));
    }

    public List<Envio> envios() {
        return List.copyOf(envios);
    }
}
