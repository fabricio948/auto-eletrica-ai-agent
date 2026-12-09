package br.com.mdautoeletrica.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.LlmClient;
import br.com.mdautoeletrica.application.LlmClientException;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatCliRunnerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2024-01-01T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Test
    void deveConversarAteComandoSair() {
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?");
        ChatCliRunner runner = runnerCom(llm);
        Saida saida = new Saida();

        runner.iniciar(entrada("Bom dia!\nsair\n"), saida.writer());

        String texto = saida.conteudo();
        assertTrue(texto.contains("Assistente Virtual"));
        assertTrue(texto.contains("Você:"));
        assertTrue(texto.contains("Agente: Olá! Como posso ajudar?"));
        assertTrue(texto.contains("Até logo"));
        assertEquals(List.of("Bom dia!"), llm.mensagens);
    }

    @Test
    void deveEncerrarComExitIgnorandoMaiusculasEEspacos() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        runnerCom(llm).iniciar(entrada("  EXIT  \n"), saida.writer());

        assertTrue(llm.mensagens.isEmpty());
        assertTrue(saida.conteudo().contains("Até logo"));
    }

    @Test
    void deveEncerrarQuandoFluxoDeEntradaTerminar() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        runnerCom(llm).iniciar(entrada(""), saida.writer());

        String texto = saida.conteudo();
        assertTrue(texto.contains("Até logo"));
        assertFalse(texto.contains("Agente:"));
        assertTrue(llm.mensagens.isEmpty());
    }

    @Test
    void deveIgnorarLinhasEmBranco() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        runnerCom(llm).iniciar(entrada("\n   \n\t\nsair\n"), saida.writer());

        assertTrue(llm.mensagens.isEmpty());
    }

    @Test
    void deveTratarFalhaDoLlmSemEncerrarOChat() {
        LlmClientFake llm = new LlmClientFake("resposta ok", 1);
        Saida saida = new Saida();

        runnerCom(llm).iniciar(entrada("oi\noi de novo\nsair\n"), saida.writer());

        String texto = saida.conteudo();
        assertTrue(texto.contains("não consegui obter resposta agora (Falha simulada)"));
        assertTrue(texto.contains("Agente: resposta ok"));
        assertTrue(texto.contains("Até logo"));
        assertEquals(2, llm.chamadas);
        assertEquals(List.of("oi de novo"), llm.mensagens);
    }

    @Test
    void deveRecusarServicoNulo() {
        assertThrows(NullPointerException.class, () -> new ChatCliRunner(null));
    }

    private static ChatCliRunner runnerCom(LlmClient llm) {
        return new ChatCliRunner(new AtendimentoService(llm, CLOCK));
    }

    private static BufferedReader entrada(String texto) {
        return new BufferedReader(new StringReader(texto));
    }

    private static final class Saida {

        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final PrintWriter writer = new PrintWriter(bytes, true, StandardCharsets.UTF_8);

        private PrintWriter writer() {
            return writer;
        }

        private String conteudo() {
            writer.flush();
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }

    private static final class LlmClientFake implements LlmClient {

        private final String resposta;
        private final int falharNaChamada;
        private final List<String> mensagens = new ArrayList<>();
        private int chamadas;

        private LlmClientFake(String resposta) {
            this(resposta, -1);
        }

        private LlmClientFake(String resposta, int falharNaChamada) {
            this.resposta = resposta;
            this.falharNaChamada = falharNaChamada;
        }

        @Override
        public String gerarResposta(String promptSistema, String mensagemUsuario) {
            chamadas++;
            if (chamadas == falharNaChamada) {
                throw new LlmClientException("Falha simulada");
            }
            mensagens.add(mensagemUsuario);
            return resposta;
        }
    }
}
