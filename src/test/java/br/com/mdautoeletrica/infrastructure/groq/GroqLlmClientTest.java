package br.com.mdautoeletrica.infrastructure.groq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.mdautoeletrica.application.LlmClientException;
import br.com.mdautoeletrica.application.MensagemLlm;
import br.com.mdautoeletrica.infrastructure.config.GroqProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GroqLlmClientTest {

    private static final String URL_CHAT = "https://api.groq.com/openai/v1/chat/completions";

    private static final String RESPOSTA_OK = """
            {
              "id": "chatcmpl-1",
              "choices": [
                {
                  "index": 0,
                  "message": { "role": "assistant", "content": "Olá, tudo bem?" },
                  "finish_reason": "stop"
                }
              ]
            }
            """;

    private MockRestServiceServer server;
    private GroqLlmClient cliente;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.groq.com/openai/v1");
        server = MockRestServiceServer.bindTo(builder).build();
        GroqProperties properties = new GroqProperties(
                "https://api.groq.com/openai/v1",
                "chave-teste",
                "openai/gpt-oss-120b",
                0.2,
                Duration.ofSeconds(5));
        cliente = new GroqLlmClient(builder.build(), properties);
    }

    @Test
    void deveEnviarHistoricoCompletoERetornarConteudoTextual() {
        server.expect(requestTo(URL_CHAT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer chave-teste"))
                .andExpect(content().json("""
                        {
                          "model": "openai/gpt-oss-120b",
                          "messages": [
                            { "role": "system", "content": "seja breve" },
                            { "role": "user", "content": "Oi" },
                            { "role": "assistant", "content": "Olá!" },
                            { "role": "user", "content": "E o horário?" }
                          ],
                          "temperature": 0.2
                        }
                        """))
                .andRespond(withSuccess(RESPOSTA_OK, MediaType.APPLICATION_JSON));

        String resposta = cliente.gerarResposta(List.of(
                MensagemLlm.sistema("seja breve"),
                MensagemLlm.usuario("Oi"),
                MensagemLlm.assistente("Olá!"),
                MensagemLlm.usuario("E o horário?")));

        assertEquals("Olá, tudo bem?", resposta);
        server.verify();
    }

    @Test
    void deveLancarExcecaoEmErroHttp() {
        server.expect(requestTo(URL_CHAT))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"Invalid API Key\"}}"));

        LlmClientException excecao = assertThrows(LlmClientException.class,
                () -> cliente.gerarResposta(List.of(MensagemLlm.usuario("Oi"))));

        assertTrue(excecao.getMessage().contains("401"));
        assertTrue(excecao.getMessage().contains("Invalid API Key"));
        assertNotNull(excecao.getCause());
        server.verify();
    }

    @Test
    void deveLancarExcecaoQuandoRespostaNaoTiverEscolhas() {
        server.expect(requestTo(URL_CHAT))
                .andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        assertThrows(LlmClientException.class,
                () -> cliente.gerarResposta(List.of(MensagemLlm.usuario("Oi"))));
        server.verify();
    }

    @Test
    void deveLancarExcecaoQuandoConteudoForVazio() {
        server.expect(requestTo(URL_CHAT))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"   "}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(LlmClientException.class,
                () -> cliente.gerarResposta(List.of(MensagemLlm.usuario("Oi"))));
        server.verify();
    }

    @Test
    void deveLancarExcecaoQuandoCorpoForVazio() {
        server.expect(requestTo(URL_CHAT))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(LlmClientException.class,
                () -> cliente.gerarResposta(List.of(MensagemLlm.usuario("Oi"))));
        server.verify();
    }

    @Test
    void deveRecusarListaNulaOuVazia() {
        assertThrows(NullPointerException.class, () -> cliente.gerarResposta(null));
        assertThrows(IllegalArgumentException.class, () -> cliente.gerarResposta(List.of()));
    }
}
