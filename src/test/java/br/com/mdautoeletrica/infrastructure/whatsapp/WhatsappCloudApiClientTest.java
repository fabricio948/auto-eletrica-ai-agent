package br.com.mdautoeletrica.infrastructure.whatsapp;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.mdautoeletrica.infrastructure.config.WhatsappProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WhatsappCloudApiClientTest {

    private static final String API_URL = "https://graph.facebook.com/v21.0";
    private static final String PHONE_NUMBER_ID = "123456";

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void configurar() {
        builder = RestClient.builder().baseUrl(API_URL);
        server = MockRestServiceServer.bindTo(builder).build();
    }

    @Test
    void deveEnviarTextoParaODestinatarioComTokenDeAcesso() {
        server.expect(requestTo(API_URL + "/" + PHONE_NUMBER_ID + "/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andExpect(content().json("""
                        {"messaging_product":"whatsapp","to":"5551999990000",
                        "type":"text","text":{"body":"Olá!"}}
                        """))
                .andRespond(withSuccess());

        cliente(properties()).enviarTexto("5551999990000", "Olá!");

        server.verify();
    }

    @Test
    void deveEnviarParaCadaRemetenteSemRedirecionarParaNumeroDeTeste() {
        server.expect(requestTo(API_URL + "/" + PHONE_NUMBER_ID + "/messages"))
                .andExpect(content().json("""
                        {"messaging_product":"whatsapp","to":"5551111111111",
                        "type":"text","text":{"body":"Oi"}}
                        """))
                .andRespond(withSuccess());
        server.expect(requestTo(API_URL + "/" + PHONE_NUMBER_ID + "/messages"))
                .andExpect(content().json("""
                        {"messaging_product":"whatsapp","to":"5551222222222",
                        "type":"text","text":{"body":"Oi"}}
                        """))
                .andRespond(withSuccess());

        WhatsappCloudApiClient cliente = cliente(properties());
        cliente.enviarTexto("5551111111111", "Oi");
        cliente.enviarTexto("5551222222222", "Oi");

        server.verify();
    }

    @Test
    void naoDeveChamarAApiQuandoEnvioDesabilitado() {
        cliente(new WhatsappProperties(false, "verify", "access-token", PHONE_NUMBER_ID,
                API_URL)).enviarTexto("5551999990000", "Oi");

        server.verify();
    }

    private WhatsappCloudApiClient cliente(WhatsappProperties properties) {
        return new WhatsappCloudApiClient(builder.build(), properties);
    }

    private static WhatsappProperties properties() {
        return new WhatsappProperties(true, "verify", "access-token", PHONE_NUMBER_ID, API_URL);
    }
}
