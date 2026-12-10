package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.testutil.BaseConhecimentoRepositoryFake;
import br.com.mdautoeletrica.testutil.LlmClientFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class AtendimentoServiceTest {

    private static final ZoneId FUSO_BRASILIA = ZoneId.of("America/Sao_Paulo");

    @Test
    void deveIncluirSituacaoAbertaNoSystemPromptDentroDoHorarioComercial() {
        LlmClientFake llm = new LlmClientFake("Como posso ajudar?");
        // 2024-01-01 (segunda) 13:00 UTC = 10:00 em São Paulo
        AtendimentoService service = service(llm, clockEm("2024-01-01T13:00:00Z"));

        service.iniciarSessao().enviar("Oi");

        List<MensagemLlm> primeiraChamada = llm.chamadas().getFirst();
        assertEquals(PapelMensagem.SISTEMA, primeiraChamada.getFirst().papel());
        assertTrue(primeiraChamada.getFirst().conteudo().contains("ABERTA"));
        assertTrue(primeiraChamada.getFirst().conteudo().contains("R$ 50,00"));
        assertTrue(primeiraChamada.getFirst().conteudo().contains("[ABRIR_OS]"));
    }

    @Test
    void deveIncluirSituacaoFechadaNoSystemPromptForaDoHorarioComercial() {
        LlmClientFake llm = new LlmClientFake("Volte amanhã!");
        // 2024-01-06 (sábado) 15:00 UTC = 12:00 em São Paulo
        AtendimentoService service = service(llm, clockEm("2024-01-06T15:00:00Z"));

        service.iniciarSessao().enviar("Olá");

        assertTrue(llm.chamadas().getFirst().getFirst().conteudo().contains("FECHADA"));
    }

    @Test
    void deveRecusarDependenciasNulas() {
        LlmClient llm = new LlmClientFake("ok");
        AgendamentoService agendamento = new AgendamentoService(
                new OrdemServicoRepositoryFake("OS-0001"));
        BaseConhecimentoRepository baseConhecimento = new BaseConhecimentoRepositoryFake();

        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new AtendimentoService(
                                null, agendamento, baseConhecimento, Clock.systemUTC())),
                () -> assertThrows(NullPointerException.class,
                        () -> new AtendimentoService(
                                llm, null, baseConhecimento, Clock.systemUTC())),
                () -> assertThrows(NullPointerException.class,
                        () -> new AtendimentoService(
                                llm, agendamento, null, Clock.systemUTC())),
                () -> assertThrows(NullPointerException.class,
                        () -> new AtendimentoService(llm, agendamento, baseConhecimento, null)));
    }

    private static AtendimentoService service(LlmClient llm, Clock clock) {
        return new AtendimentoService(
                llm, new AgendamentoService(new OrdemServicoRepositoryFake("OS-0001")),
                new BaseConhecimentoRepositoryFake(), clock);
    }

    private static Clock clockEm(String instanteUtc) {
        return Clock.fixed(Instant.parse(instanteUtc), FUSO_BRASILIA);
    }
}
