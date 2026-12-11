package br.com.mdautoeletrica.web;

import br.com.mdautoeletrica.application.EventoMensagemWhatsapp;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Interpreta o payload do webhook do WhatsApp Cloud API, extraindo apenas
 * mensagens de texto válidas. Eventos de status, mídia e mensagens enviadas
 * pelo próprio número comercial (loop) são ignorados.
 */
@Component
public class WhatsappWebhookParser {

    private final ObjectMapper objectMapper;

    public WhatsappWebhookParser(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper não pode ser nulo");
    }

    /**
     * Extrai as mensagens de texto do payload.
     *
     * @throws IllegalArgumentException quando o corpo estiver vazio ou malformado
     */
    public List<EventoMensagemWhatsapp> extrairEventos(String corpoJson) {
        if (corpoJson == null || corpoJson.isBlank()) {
            throw new IllegalArgumentException("corpo da requisição vazio");
        }

        JsonNode raiz;
        try {
            raiz = objectMapper.readTree(corpoJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("corpo da requisição inválido", e);
        }
        if (raiz == null || !raiz.isObject()) {
            throw new IllegalArgumentException("corpo da requisição inválido");
        }

        JsonNode entradas = raiz.path("entry");
        if (!entradas.isArray()) {
            return List.of();
        }

        List<EventoMensagemWhatsapp> eventos = new ArrayList<>();
        for (JsonNode entrada : entradas) {
            for (JsonNode mudanca : entrada.path("changes")) {
                JsonNode valor = mudanca.path("value");
                String numeroComercial = digitos(valor.path("metadata")
                        .path("display_phone_number").asText(""));
                for (JsonNode mensagem : valor.path("messages")) {
                    eventoTexto(mensagem, numeroComercial).ifPresent(eventos::add);
                }
            }
        }
        return eventos;
    }

    private static Optional<EventoMensagemWhatsapp> eventoTexto(JsonNode mensagem,
                                                                String numeroComercial) {
        if (!"text".equals(mensagem.path("type").asText())) {
            return Optional.empty();
        }
        String remetente = mensagem.path("from").asText("").strip();
        String texto = mensagem.path("text").path("body").asText("").strip();
        if (remetente.isBlank() || texto.isBlank()) {
            return Optional.empty();
        }
        if (!numeroComercial.isBlank() && numeroComercial.equals(digitos(remetente))) {
            return Optional.empty();
        }
        return Optional.of(new EventoMensagemWhatsapp(
                mensagem.path("id").asText(""), remetente, texto));
    }

    private static String digitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }
}
