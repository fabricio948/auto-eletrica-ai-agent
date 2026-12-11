package br.com.mdautoeletrica.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.application.AgendamentoService;
import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.ConsultaBaseConhecimentoService;
import br.com.mdautoeletrica.application.ConsultaOrdensServicoService;
import br.com.mdautoeletrica.application.SessaoAtendimento;
import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import br.com.mdautoeletrica.domain.EnderecoAtendimento;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.testutil.BaseConhecimentoRepositoryFake;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import br.com.mdautoeletrica.testutil.LlmClientFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ChatCliRunnerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-14T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Test
    void deveConversarAteComandoSair() {
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "Bom dia!\nsair\n", saida);

        String texto = saida.conteudo();
        assertTrue(texto.contains("Assistente Virtual"));
        assertTrue(texto.contains("Agente: Olá! Como posso ajudar?"));
        assertTrue(texto.contains("Até logo"));
        assertFalse(llm.chamadas().isEmpty());
    }

    @Test
    void deveListarOrdensDeServicoComComandoOs() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0002");
        repositorio.salvar(novaOrdemServico());
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, repositorio), "/os\nsair\n", saida);

        String texto = saida.conteudo();
        assertTrue(texto.contains("Ordens de serviço registradas"));
        assertTrue(texto.contains("OS-0001"));
        assertTrue(texto.contains("Maria Silva"));
        assertTrue(texto.contains("Fiat Uno 2015"));
        assertTrue(texto.contains("Pix R$ 100,00"));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveExibirEnderecoDeSocorroNoComandoOs() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0002");
        repositorio.salvar(novaOrdemServicoSocorro());
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, repositorio), "/os\nsair\n", saida);

        assertTrue(saida.conteudo().contains(
                "Endereço: Rua das Flores, 123 - CEP 12345-678"));
    }

    @Test
    void deveInformarQuandoNaoHaOrdensRegistradas() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "/os\nsair\n", saida);

        assertTrue(saida.conteudo().contains("Nenhuma ordem de serviço registrada."));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveEncerrarComExitIgnorandoMaiusculasEEspacos() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "  EXIT  \n", saida);

        assertTrue(llm.chamadas().isEmpty());
        assertTrue(saida.conteudo().contains("Até logo"));
    }

    @Test
    void deveEncerrarQuandoFluxoDeEntradaTerminar() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "", saida);

        String texto = saida.conteudo();
        assertTrue(texto.contains("Até logo"));
        assertFalse(texto.contains("Agente:"));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveIgnorarLinhasEmBranco() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "\n   \n\t\nsair\n", saida);

        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveTratarFalhaDoLlmSemEncerrarOChat() {
        LlmClientFake llm = new LlmClientFake(1, "resposta ok");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")),
                "oi\noi de novo\nsair\n", saida);

        String texto = saida.conteudo();
        assertTrue(texto.contains("não consegui obter resposta agora (Falha simulada)"));
        assertTrue(texto.contains("Agente: resposta ok"));
        assertTrue(texto.contains("Até logo"));
        assertEquals(2, llm.chamadas().size());
    }

    @Test
    void deveListarDocumentosDaBaseDeConhecimentoComComandoRag() {
        BaseConhecimentoRepositoryFake baseConhecimento = new BaseConhecimentoRepositoryFake();
        baseConhecimento.salvar(DocumentoConhecimento.novo(
                "Bateria: teste, carga e troca",
                "Serviços",
                "Testamos e trocamos baterias de carros e utilitários."));
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001"), baseConhecimento),
                "/rag bateria\nsair\n", saida);

        String texto = saida.conteudo();
        assertTrue(texto.contains("Documentos recuperados para \"bateria\""));
        assertTrue(texto.contains("Bateria: teste, carga e troca"));
        assertTrue(texto.contains("[Serviços]"));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveInformarQuandoNenhumDocumentoForEncontradoNoRag() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")),
                "/rag helicóptero\nsair\n", saida);

        assertTrue(saida.conteudo().contains("Nenhum documento encontrado para \"helicóptero\"."));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveExplicarUsoDoComandoRagSemTermo() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        Saida saida = new Saida();

        executar(fluxo(llm, new OrdemServicoRepositoryFake("OS-0001")), "/rag\nsair\n", saida);

        assertTrue(saida.conteudo().contains("Uso: /rag <termo>"));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveRecusarDependenciasNulas() {
        BaseConhecimentoRepositoryFake baseConhecimento = new BaseConhecimentoRepositoryFake();
        AtendimentoService atendimento = new AtendimentoService(
                new LlmClientFake("ok"),
                new AgendamentoService(
                        new OrdemServicoRepositoryFake("OS-0001"), new ClienteRepositoryFake(),
                        EnviadorEmailOsFake.desabilitado()),
                baseConhecimento,
                CLOCK);
        ConsultaOrdensServicoService consulta = new ConsultaOrdensServicoService(
                new OrdemServicoRepositoryFake("OS-0001"));
        ConsultaBaseConhecimentoService consultaBase =
                new ConsultaBaseConhecimentoService(baseConhecimento);

        assertThrows(NullPointerException.class,
                () -> new ChatCliRunner(null, consulta, consultaBase));
        assertThrows(NullPointerException.class,
                () -> new ChatCliRunner(atendimento, null, consultaBase));
        assertThrows(NullPointerException.class,
                () -> new ChatCliRunner(atendimento, consulta, null));
    }

    private static Fluxo fluxo(LlmClientFake llm, OrdemServicoRepositoryFake repositorio) {
        return fluxo(llm, repositorio, new BaseConhecimentoRepositoryFake());
    }

    private static Fluxo fluxo(LlmClientFake llm, OrdemServicoRepositoryFake repositorio,
                               BaseConhecimentoRepositoryFake baseConhecimento) {
        AtendimentoService atendimento = new AtendimentoService(
                llm, new AgendamentoService(repositorio, new ClienteRepositoryFake(),
                        EnviadorEmailOsFake.desabilitado()),
                baseConhecimento, CLOCK);
        ConsultaOrdensServicoService consulta = new ConsultaOrdensServicoService(repositorio);
        ConsultaBaseConhecimentoService consultaBase =
                new ConsultaBaseConhecimentoService(baseConhecimento);
        return new Fluxo(new ChatCliRunner(atendimento, consulta, consultaBase),
                atendimento.iniciarSessao());
    }

    private static void executar(Fluxo fluxo, String textoEntrada, Saida saida) {
        fluxo.runner().iniciar(entrada(textoEntrada), saida.writer(), fluxo.sessao());
    }

    private static BufferedReader entrada(String texto) {
        return new BufferedReader(new StringReader(texto));
    }

    private static OrdemServico novaOrdemServico() {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico("OS-0001", 1, "Maria Silva", "11 99999-0000",
                "Fiat Uno 2015", "Troca de bateria",
                TipoServico.OFICINA, FormaPagamento.PIX, orcamento,
                LocalDateTime.of(2026, 12, 14, 10, 0), StatusOrdemServico.ABERTA);
    }

    private static OrdemServico novaOrdemServicoSocorro() {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("500.00"), new BigDecimal("520.00"), TipoServico.SOCORRO);
        return new OrdemServico("OS-0004", 1, "João Souza", "11 98888-7777",
                "Gol 2018", "Pane seca", TipoServico.SOCORRO, FormaPagamento.PIX,
                orcamento, LocalDateTime.of(2026, 12, 14, 10, 0),
                StatusOrdemServico.ABERTA,
                new EnderecoAtendimento("Rua das Flores", "123", "12345-678", null));
    }

    private record Fluxo(ChatCliRunner runner, SessaoAtendimento sessao) {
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
}
