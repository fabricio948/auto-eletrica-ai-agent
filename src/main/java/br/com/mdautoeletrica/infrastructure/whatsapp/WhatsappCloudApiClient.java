package br.com.mdautoeletrica.infrastructure.whatsapp;

import br.com.mdautoeletrica.application.EnviadorMensagemWhatsapp;
import br.com.mdautoeletrica.infrastructure.config.WhatsappProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Adaptador da porta {@link EnviadorMensagemWhatsapp} para o WhatsApp Cloud API
 * da Meta, usando {@link RestClient}. Quando {@code WHATSAPP_TEST_REFERENCE_PHONE}
 * está preenchido, todos os envios são redirecionados para esse número.
 */
@Component
public class WhatsappCloudApiClient implements EnviadorMensagemWhatsapp {

    private static final Logger LOG = LoggerFactory.getLogger(WhatsappCloudApiClient.class);
    private static final String CAMINHO_MENSAGENS = "/%s/messages";

    private final RestClient restClient;
    private final WhatsappProperties properties;

    public WhatsappCloudApiClient(
            @Qualifier("whatsappRestClient") RestClient restClient,
            WhatsappProperties properties) {
        this.restClient = Objects.requireNonNull(restClient, "restClient não pode ser nulo");
        this.properties = Objects.requireNonNull(properties, "properties não pode ser nulo");
    }

    @Override
    public void enviarTexto(String destinatario, String texto) {
        Objects.requireNonNull(destinatario, "destinatario não pode ser nulo");
        Objects.requireNonNull(texto, "texto não pode ser nulo");
        if (!properties.envioConfigurado()) {
            LOG.warn("Envio de WhatsApp desabilitado ou incompleto; mensagem para {} não enviada.",
                    destinatario);
            return;
        }

        String destino = properties.testReferencePhone().isBlank()
                ? destinatario
                : properties.testReferencePhone();
        Requisicao requisicao = new Requisicao("whatsapp", destino, "text", new Texto(texto));

        restClient.post()
                .uri(CAMINHO_MENSAGENS.formatted(properties.phoneNumberId()))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.accessToken())
                .body(requisicao)
                .retrieve()
                .toBodilessEntity();

        LOG.info("Mensagem de WhatsApp enviada para {}.", destino);
    }

    private record Requisicao(
            @JsonProperty("messaging_product") String messagingProduct,
            String to,
            String type,
            Texto text) {
    }

    private record Texto(String body) {
    }
}
