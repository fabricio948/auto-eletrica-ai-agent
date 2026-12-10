package br.com.mdautoeletrica.infrastructure.groq;

import br.com.mdautoeletrica.application.LlmClient;
import br.com.mdautoeletrica.application.LlmClientException;
import br.com.mdautoeletrica.application.MensagemLlm;
import br.com.mdautoeletrica.application.PapelMensagem;
import br.com.mdautoeletrica.infrastructure.config.GroqProperties;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Adaptador da porta {@link LlmClient} para a API de chat da Groq,
 * compatível com o formato OpenAI ({@code POST /chat/completions}).
 * O histórico completo (system prompt + conversa) é enviado na requisição.
 */
@Component
public class GroqLlmClient implements LlmClient {

    private static final String CAMINHO_CHAT = "/chat/completions";

    private final RestClient restClient;
    private final GroqProperties properties;

    public GroqLlmClient(RestClient groqRestClient, GroqProperties properties) {
        this.restClient = Objects.requireNonNull(groqRestClient, "groqRestClient não pode ser nulo");
        this.properties = Objects.requireNonNull(properties, "properties não pode ser nulo");
    }

    @Override
    public String gerarResposta(List<MensagemLlm> mensagens) {
        Objects.requireNonNull(mensagens, "mensagens não podem ser nulas");
        if (mensagens.isEmpty()) {
            throw new IllegalArgumentException("mensagens não podem ser vazias");
        }

        GroqRequest requisicao = new GroqRequest(
                properties.model(),
                mensagens.stream().map(GroqLlmClient::paraMensagemApi).toList(),
                properties.temperature());

        try {
            GroqResponse resposta = restClient.post()
                    .uri(CAMINHO_CHAT)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                    .body(requisicao)
                    .retrieve()
                    .body(GroqResponse.class);
            return extrairConteudo(resposta);
        } catch (RestClientResponseException e) {
            throw new LlmClientException(
                    "Falha ao consultar a Groq: HTTP " + e.getStatusCode().value() + detalhe(e), e);
        } catch (RestClientException e) {
            throw new LlmClientException("Falha de comunicação com a Groq", e);
        }
    }

    private static MensagemApi paraMensagemApi(MensagemLlm mensagem) {
        return new MensagemApi(role(mensagem.papel()), mensagem.conteudo());
    }

    private static String role(PapelMensagem papel) {
        return switch (papel) {
            case SISTEMA -> "system";
            case USUARIO -> "user";
            case ASSISTENTE -> "assistant";
        };
    }

    private static String detalhe(RestClientResponseException e) {
        String corpo = e.getResponseBodyAsString();
        if (corpo == null || corpo.isBlank()) {
            return "";
        }
        String resumido = corpo.length() > 300 ? corpo.substring(0, 300) + "..." : corpo;
        return ": " + resumido;
    }

    private static String extrairConteudo(GroqResponse resposta) {
        if (resposta == null || resposta.choices() == null || resposta.choices().isEmpty()) {
            throw new LlmClientException("A Groq retornou uma resposta vazia");
        }
        MensagemApi mensagem = resposta.choices().getFirst().message();
        if (mensagem == null || mensagem.content() == null || mensagem.content().isBlank()) {
            throw new LlmClientException("A Groq retornou uma resposta sem conteúdo textual");
        }
        return mensagem.content().trim();
    }

    private record GroqRequest(String model, List<MensagemApi> messages, Double temperature) {
    }

    private record MensagemApi(String role, String content) {
    }

    private record GroqResponse(List<Escolha> choices) {
    }

    private record Escolha(MensagemApi message) {
    }
}
