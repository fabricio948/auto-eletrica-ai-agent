package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.testutil.BaseConhecimentoRepositoryFake;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import br.com.mdautoeletrica.testutil.EnviadorMensagemWhatsappFake;
import br.com.mdautoeletrica.testutil.LlmClientFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProcessadorMensagemWhatsappTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-14T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Test
    void deveEnviarRespostaParaRemetenteEManterSessaoPorTelefone() {
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?", "Pode ser segunda às 10h.");
        EnviadorMensagemWhatsappFake enviador = new EnviadorMensagemWhatsappFake();
        ProcessadorMensagemWhatsapp processador = processador(llm, enviador);

        processador.processar(new EventoMensagemWhatsapp("wamid.1", "5551999990000", "Oi"));
        processador.processar(new EventoMensagemWhatsapp("wamid.2", "5551999990000", "Segunda?"));

        assertEquals(List.of(
                new EnviadorMensagemWhatsappFake.Envio("5551999990000", "Olá! Como posso ajudar?"),
                new EnviadorMensagemWhatsappFake.Envio("5551999990000", "Pode ser segunda às 10h.")),
                enviador.envios());
        assertEquals(4, llm.chamadas().get(1).size(),
                "a segunda chamada deve carregar o histórico da sessão");
    }

    @Test
    void deveIgnorarMensagemDuplicadaPeloMessageId() {
        LlmClientFake llm = new LlmClientFake("Olá!");
        EnviadorMensagemWhatsappFake enviador = new EnviadorMensagemWhatsappFake();
        ProcessadorMensagemWhatsapp processador = processador(llm, enviador);
        EventoMensagemWhatsapp evento =
                new EventoMensagemWhatsapp("wamid.duplicada", "5551999990000", "Oi");

        processador.processar(evento);
        processador.processar(evento);

        assertEquals(1, llm.chamadas().size());
        assertEquals(1, enviador.envios().size());
    }

    @Test
    void deveIsolarSessoesDeTelefonesDiferentes() {
        LlmClientFake llm = new LlmClientFake("Olá!");
        EnviadorMensagemWhatsappFake enviador = new EnviadorMensagemWhatsappFake();
        ProcessadorMensagemWhatsapp processador = processador(llm, enviador);

        processador.processar(new EventoMensagemWhatsapp("wamid.a", "5551111111111", "Oi"));
        processador.processar(new EventoMensagemWhatsapp("wamid.b", "5552222222222", "Oi"));

        assertEquals(List.of("5551111111111", "5552222222222"),
                enviador.envios().stream()
                        .map(EnviadorMensagemWhatsappFake.Envio::destinatario)
                        .toList());
        assertEquals(2, llm.chamadas().get(1).size(),
                "a segunda sessão não pode herdar o histórico da primeira");
    }

    @Test
    void deveEnviarMensagemAmigavelQuandoLlmFalhar() {
        LlmClientFake llm = new LlmClientFake(1, "nunca usada");
        EnviadorMensagemWhatsappFake enviador = new EnviadorMensagemWhatsappFake();
        ProcessadorMensagemWhatsapp processador = processador(llm, enviador);

        processador.processar(new EventoMensagemWhatsapp("wamid.erro", "5551999990000", "Oi"));

        assertEquals(1, enviador.envios().size());
        assertTrue(enviador.envios().getFirst().texto().contains("Não consegui responder"));
    }

    @Test
    void naoDevePropagarFalhaDoEnviador() {
        LlmClientFake llm = new LlmClientFake("Olá!");
        ProcessadorMensagemWhatsapp processador =
                processador(llm, EnviadorMensagemWhatsappFake.comFalha());

        processador.processar(new EventoMensagemWhatsapp("wamid.falha", "5551999990000", "Oi"));

        assertEquals(1, llm.chamadas().size());
    }

    private static ProcessadorMensagemWhatsapp processador(LlmClientFake llm,
                                                           EnviadorMensagemWhatsapp enviador) {
        AtendimentoService atendimento = new AtendimentoService(llm,
                new AgendamentoService(new OrdemServicoRepositoryFake("OS-0001"),
                        new ClienteRepositoryFake(), EnviadorEmailOsFake.desabilitado()),
                new BaseConhecimentoRepositoryFake(), CLOCK);
        return new ProcessadorMensagemWhatsapp(
                new GerenciadorSessoesAtendimento(atendimento), enviador);
    }
}
