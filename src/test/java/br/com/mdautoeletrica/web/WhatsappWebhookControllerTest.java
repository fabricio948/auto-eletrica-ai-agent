package br.com.mdautoeletrica.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.mdautoeletrica.application.AgendamentoService;
import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.GerenciadorSessoesAtendimento;
import br.com.mdautoeletrica.application.ProcessadorMensagemWhatsapp;
import br.com.mdautoeletrica.infrastructure.config.WhatsappProperties;
import br.com.mdautoeletrica.testutil.BaseConhecimentoRepositoryFake;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import br.com.mdautoeletrica.testutil.EnviadorMensagemWhatsappFake;
import br.com.mdautoeletrica.testutil.LlmClientFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class WhatsappWebhookControllerTest {

    private static final String VERIFY_TOKEN = "token-secreto";
    private static final String NUMERO_COMERCIAL = "5551988887777";
    private static final String REMETENTE = "5551999990000";
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-14T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private EnviadorMensagemWhatsappFake enviador;
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        enviador = new EnviadorMensagemWhatsappFake();
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?");
        AtendimentoService atendimento = new AtendimentoService(llm,
                new AgendamentoService(new OrdemServicoRepositoryFake("OS-0001"),
                        new ClienteRepositoryFake(), EnviadorEmailOsFake.desabilitado()),
                new BaseConhecimentoRepositoryFake(), CLOCK);
        ProcessadorMensagemWhatsapp processador = new ProcessadorMensagemWhatsapp(
                new GerenciadorSessoesAtendimento(atendimento), enviador);
        WhatsappProperties properties = new WhatsappProperties(true, VERIFY_TOKEN,
                "access-token", "123456", null);

        mockMvc = MockMvcBuilders.standaloneSetup(new WhatsappWebhookController(
                        properties, new WhatsappWebhookParser(new ObjectMapper()), processador))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void deveValidarTokenEDevolverChallengeNoGet() throws Exception {
        mockMvc.perform(get("/api/webhooks/whatsapp")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", VERIFY_TOKEN)
                        .param("hub.challenge", "987654"))
                .andExpect(status().isOk())
                .andExpect(content().string("987654"));
    }

    @Test
    void deveRetornarForbiddenEmJsonQuandoTokenForInvalido() throws Exception {
        mockMvc.perform(get("/api/webhooks/whatsapp")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "token-errado")
                        .param("hub.challenge", "987654"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.erro").value("token de verificação inválido"));
    }

    @Test
    void deveRetornarForbiddenQuandoModoNaoForSubscribe() throws Exception {
        mockMvc.perform(get("/api/webhooks/whatsapp")
                        .param("hub.mode", "unsubscribe")
                        .param("hub.verify_token", VERIFY_TOKEN)
                        .param("hub.challenge", "987654"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void deveProcessarMensagemDeTextoEEnviarResposta() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTexto("wamid.1", REMETENTE, "Oi")))
                .andExpect(status().isOk());

        assertEquals(1, enviador.envios().size());
        assertEquals(REMETENTE, enviador.envios().getFirst().destinatario());
        assertEquals("Olá! Como posso ajudar?", enviador.envios().getFirst().texto());
    }

    @Test
    void deveEnviarRespostaParaCadaRemetenteDoPayload() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTexto("wamid.remetente.a", "5551111111111", "Oi")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTexto("wamid.remetente.b", "5551222222222", "Oi")))
                .andExpect(status().isOk());

        assertEquals(List.of(
                new EnviadorMensagemWhatsappFake.Envio("5551111111111",
                        "Olá! Como posso ajudar?"),
                new EnviadorMensagemWhatsappFake.Envio("5551222222222",
                        "Olá! Como posso ajudar?")),
                enviador.envios());
    }

    @Test
    void deveIgnorarEventosQueNaoSejamMensagemDeTexto() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadImagem("wamid.2", REMETENTE)))
                .andExpect(status().isOk());

        assertEquals(0, enviador.envios().size());
    }

    @Test
    void deveIgnorarEventoEnviadoPeloProprioNumeroComercial() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadTexto("wamid.3", NUMERO_COMERCIAL, "Oi")))
                .andExpect(status().isOk());

        assertEquals(0, enviador.envios().size());
    }

    @Test
    void deveIgnorarMessageIdDuplicadoNoPost() throws Exception {
        String payload = payloadTexto("wamid.repetido", REMETENTE, "Oi");
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        assertEquals(1, enviador.envios().size());
    }

    @Test
    void deveRetornarBadRequestEmJsonParaPayloadMalformado() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entry\": ["))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.erro").value("corpo da requisição inválido"));
    }

    @Test
    void deveRetornarBadRequestEmJsonParaCorpoVazio() throws Exception {
        mockMvc.perform(post("/api/webhooks/whatsapp")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.erro").value("corpo da requisição vazio"));
    }

    private static String payloadTexto(String messageId, String remetente, String texto) {
        return """
                {"object":"whatsapp_business_account","entry":[{"id":"1","changes":[{"value":{
                "messaging_product":"whatsapp",
                "metadata":{"display_phone_number":"%s"},
                "messages":[{"from":"%s","id":"%s","timestamp":"1700000000","type":"text",
                "text":{"body":"%s"}}]},"field":"messages"}]}]}
                """.formatted(NUMERO_COMERCIAL, remetente, messageId, texto);
    }

    private static String payloadImagem(String messageId, String remetente) {
        return """
                {"object":"whatsapp_business_account","entry":[{"id":"1","changes":[{"value":{
                "messaging_product":"whatsapp",
                "metadata":{"display_phone_number":"%s"},
                "messages":[{"from":"%s","id":"%s","timestamp":"1700000000","type":"image",
                "image":{"id":"media-1"}}]},"field":"messages"}]}]}
                """.formatted(NUMERO_COMERCIAL, remetente, messageId);
    }
}
