package br.com.mdautoeletrica.web;

import br.com.mdautoeletrica.application.EventoMensagemWhatsapp;
import br.com.mdautoeletrica.application.ProcessadorMensagemWhatsapp;
import br.com.mdautoeletrica.infrastructure.config.WhatsappProperties;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Webhook do WhatsApp Cloud API.
 *
 * <p>{@code GET} valida o token de verificação e devolve o challenge;
 * {@code POST} processa mensagens de texto recebidas e responde com JSON
 * padronizado em caso de requisição inválida.</p>
 */
@RestController
@RequestMapping("/api/webhooks/whatsapp")
public class WhatsappWebhookController {

    private static final String MODO_SUBSCRIBE = "subscribe";

    private final WhatsappProperties properties;
    private final WhatsappWebhookParser parser;
    private final ProcessadorMensagemWhatsapp processador;

    public WhatsappWebhookController(WhatsappProperties properties,
                                     WhatsappWebhookParser parser,
                                     ProcessadorMensagemWhatsapp processador) {
        this.properties = Objects.requireNonNull(properties, "properties não pode ser nulo");
        this.parser = Objects.requireNonNull(parser, "parser não pode ser nulo");
        this.processador = Objects.requireNonNull(processador, "processador não pode ser nulo");
    }

    @GetMapping
    public ResponseEntity<?> verificar(
            @RequestParam(name = "hub.mode", required = false) String modo,
            @RequestParam(name = "hub.verify_token", required = false) String token,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if (MODO_SUBSCRIBE.equals(modo) && properties.tokenValido(token)) {
            return ResponseEntity.ok(challenge == null ? "" : challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErroResposta("token de verificação inválido"));
    }

    @PostMapping
    public ResponseEntity<?> receber(@RequestBody(required = false) String corpo) {
        try {
            List<EventoMensagemWhatsapp> eventos = parser.extrairEventos(corpo);
            eventos.forEach(processador::processar);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ErroResposta(e.getMessage()));
        }
    }
}
