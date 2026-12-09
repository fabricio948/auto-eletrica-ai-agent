package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class AtendimentoServiceTest {

    private static final ZoneId FUSO_BRASILIA = ZoneId.of("America/Sao_Paulo");

    @Test
    void deveInformarLojaAbertaNoPromptDentroDoHorarioComercial() {
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?");
        // 2024-01-01 (segunda-feira) 13:00 UTC = 10:00 em São Paulo
        AtendimentoService service = new AtendimentoService(llm, clockEm("2024-01-01T13:00:00Z"));

        String resposta = service.responder("Bom dia!");

        assertEquals("Olá! Como posso ajudar?", resposta);
        assertEquals("Bom dia!", llm.mensagemUsuario);
        assertTrue(llm.promptSistema.contains("ABERTA"));
        assertTrue(llm.promptSistema.contains("R$ 50,00"));
    }

    @Test
    void deveInformarLojaFechadaNoPromptForaDoHorarioComercial() {
        LlmClientFake llm = new LlmClientFake("Volte amanhã!");
        // 2024-01-06 (sábado) 15:00 UTC = 12:00 em São Paulo
        AtendimentoService service = new AtendimentoService(llm, clockEm("2024-01-06T15:00:00Z"));

        service.responder("Vocês estão abertos?");

        assertTrue(llm.promptSistema.contains("FECHADA"));
    }

    @Test
    void deveRecusarMensagemNulaOuVaziaSemChamarOLlm() {
        LlmClientFake llm = new LlmClientFake("...");
        AtendimentoService service = new AtendimentoService(llm, clockEm("2024-01-01T13:00:00Z"));

        assertThrows(IllegalArgumentException.class, () -> service.responder(null));
        assertThrows(IllegalArgumentException.class, () -> service.responder("   "));
        assertNull(llm.mensagemUsuario);
    }

    @Test
    void deveRecusarDependenciasNulas() {
        assertThrows(NullPointerException.class,
                () -> new AtendimentoService(null, Clock.systemUTC()));
        assertThrows(NullPointerException.class,
                () -> new AtendimentoService(new LlmClientFake(""), null));
    }

    @Test
    void devePropagarFalhaDaPorta() {
        LlmClient llmIndisponivel = (prompt, mensagem) -> {
            throw new LlmClientException("indisponível");
        };
        AtendimentoService service = new AtendimentoService(llmIndisponivel, clockEm("2024-01-01T13:00:00Z"));

        assertThrows(LlmClientException.class, () -> service.responder("Oi"));
    }

    private static Clock clockEm(String instanteUtc) {
        return Clock.fixed(Instant.parse(instanteUtc), FUSO_BRASILIA);
    }

    private static final class LlmClientFake implements LlmClient {

        private final String resposta;
        private String promptSistema;
        private String mensagemUsuario;

        private LlmClientFake(String resposta) {
            this.resposta = resposta;
        }

        @Override
        public String gerarResposta(String promptSistema, String mensagemUsuario) {
            this.promptSistema = promptSistema;
            this.mensagemUsuario = mensagemUsuario;
            return resposta;
        }
    }
}
