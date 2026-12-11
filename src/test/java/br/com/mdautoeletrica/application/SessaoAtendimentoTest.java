package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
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
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class SessaoAtendimentoTest {

    private static final ZoneId FUSO_BRASILIA = ZoneId.of("America/Sao_Paulo");
    // 2026-12-14 (segunda-feira) 13:00 UTC = 10:00 em São Paulo
    private static final Clock CLOCK_SEGUNDA_AS_DEZ = Clock.fixed(
            Instant.parse("2026-12-14T13:00:00Z"), FUSO_BRASILIA);

    @Test
    void deveManterHistoricoDuranteASessao() {
        LlmClientFake llm = new LlmClientFake(
                "Olá! Como posso ajudar?", "Perfeito, pode ser segunda às 10h.");
        SessaoAtendimento sessao = sessao(llm, new OrdemServicoRepositoryFake("OS-0001"));

        sessao.enviar("Oi");
        sessao.enviar("Pode ser segunda às 10h?");

        List<MensagemLlm> segundaChamada = llm.ultimaChamada();
        assertEquals(
                List.of(PapelMensagem.SISTEMA, PapelMensagem.USUARIO,
                        PapelMensagem.ASSISTENTE, PapelMensagem.USUARIO),
                segundaChamada.stream().map(MensagemLlm::papel).toList());
        assertEquals("Oi", segundaChamada.get(1).conteudo());
        assertEquals("Olá! Como posso ajudar?", segundaChamada.get(2).conteudo());
        assertEquals("Pode ser segunda às 10h?", segundaChamada.get(3).conteudo());
    }

    @Test
    void deveAbrirOsDeOficinaComOrcamentoSemTaxa() {
        String resposta = """
                Perfeito, vou registrar seu agendamento.
                [ABRIR_OS]
                {"clienteNome":"Maria Silva","clienteTelefone":"11 99999-0000","clienteEmail":"maria@exemplo.com","veiculo":"Fiat Uno 2015","descricaoServico":"Troca de bateria - Fiat Uno","tipoServico":"OFICINA","formaPagamento":"PIX","valorPix":100.00,"valorCartao":110.00,"agendadoPara":"2026-12-14T10:00"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0100");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Quero agendar segunda às 10h");

        OrdemServico ordemServico = resultado.ordemServico().orElseThrow();
        assertEquals("OS-0100", ordemServico.id());
        assertTrue(ordemServico.clienteId() > 0);
        assertEquals("Fiat Uno 2015", ordemServico.veiculo());
        assertEquals(StatusOrdemServico.ABERTA, ordemServico.status());
        assertValor("0.00", ordemServico.orcamento().taxaSocorro());
        assertValor("100.00", ordemServico.orcamento().totalPix());
        assertValor("110.00", ordemServico.orcamento().totalCartao());
        assertTrue(resultado.texto().contains("OS-0100"));
        assertFalse(resultado.texto().contains("[ABRIR_OS]"));
        assertEquals(ordemServico, repositorio.salvas().get("OS-0100"));
    }

    @Test
    void deveAbrirOsDeSocorroComTaxaFixaDeCinquenta() {
        String resposta = """
                Certo, socorro confirmado para segunda às 15h.
                [ABRIR_OS]
                {"clienteNome":"João Souza","clienteTelefone":"11988887777","clienteEmail":"joao@exemplo.com","veiculo":"Gol 2018","descricaoServico":"Pane seca - Gol","tipoServico":"SOCORRO","formaPagamento":"CARTAO","valorPix":100.00,"valorCartao":110.00,"enderecoAtendimento":{"rua":"Rua das Flores","numero":"123","cep":"12345-678"},"agendadoPara":"2026-12-14T15:00"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0200");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Preciso de socorro segunda às 15h");

        OrdemServico ordemServico = resultado.ordemServico().orElseThrow();
        assertEquals("OS-0200", ordemServico.id());
        assertValor("50.00", ordemServico.orcamento().taxaSocorro());
        assertValor("150.00", ordemServico.orcamento().totalPix());
        assertValor("160.00", ordemServico.orcamento().totalCartao());
        assertTrue(resultado.texto().contains("OS-0200"));
        assertEquals(ordemServico, repositorio.salvas().get("OS-0200"));
    }

    @Test
    void deveRecusarOsForaDoHorarioComercialSemPersistir() {
        String resposta = """
                Vou verificar o sábado.
                [ABRIR_OS]
                {"clienteNome":"Maria Silva","clienteTelefone":"11 99999-0000","clienteEmail":"maria@exemplo.com","veiculo":"Fiat Uno 2015","descricaoServico":"Troca de bateria","tipoServico":"OFICINA","formaPagamento":"PIX","valorPix":100.00,"valorCartao":110.00,"agendadoPara":"2026-12-12T10:00"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0300");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Pode agendar sábado?");

        assertTrue(resultado.ordemServico().isEmpty());
        assertTrue(resultado.texto().contains("Não foi possível abrir a OS"));
        assertTrue(resultado.texto().contains("horário comercial"));
        assertTrue(repositorio.vazio());
    }

    @Test
    void deveRecusarSocorroSemEnderecoSemPersistir() {
        String resposta = """
                Vou registrar o socorro.
                [ABRIR_OS]
                {"clienteNome":"João Souza","clienteTelefone":"11988887777","clienteEmail":"joao@exemplo.com","veiculo":"Gol 2018","descricaoServico":"Pane seca - Gol","tipoServico":"SOCORRO","formaPagamento":"CARTAO","valorPix":100.00,"valorCartao":110.00,"agendadoPara":"2026-12-14T15:00"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0302");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Preciso de socorro hoje às 15h");

        assertTrue(resultado.ordemServico().isEmpty());
        assertTrue(resultado.texto().contains("endereço"));
        assertFalse(resultado.texto().contains("Vou registrar o socorro."));
        assertTrue(repositorio.vazio());
    }

    @Test
    void naoDeveExibirConfirmacaoDoLlmQuandoAgendamentoForRecusado() {
        String resposta = """
                Perfeito, seu agendamento ficou registrado para domingo às 15h.
                [ABRIR_OS]
                {"clienteNome":"Maria Silva","clienteTelefone":"11 99999-0000","clienteEmail":"maria@exemplo.com","veiculo":"Fiat Uno 2015","descricaoServico":"Troca de bateria","tipoServico":"OFICINA","formaPagamento":"PIX","valorPix":100.00,"valorCartao":110.00,"agendadoPara":"2026-12-13T15:00"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0301");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Domingo às 15h");

        assertTrue(resultado.ordemServico().isEmpty());
        assertFalse(resultado.texto().contains("ficou registrado"));
        assertTrue(resultado.texto().contains("Não foi possível abrir a OS"));
        assertTrue(resultado.texto().contains("horário comercial"));
        assertTrue(resultado.texto().contains("Me diga outro dia e horário"));
        assertTrue(repositorio.vazio());
    }

    @Test
    void deveRecusarIntencaoMalFormadaSemPersistir() {
        String resposta = """
                Vou registrar.
                [ABRIR_OS]
                {"clienteNome":"Maria Silva","tipoServico":"XPT0"}
                [/ABRIR_OS]
                """;
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0400");
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Quero agendar");

        assertTrue(resultado.ordemServico().isEmpty());
        assertTrue(resultado.texto().contains("Não foi possível abrir a OS"));
        assertFalse(resultado.texto().contains("[ABRIR_OS]"));
        assertTrue(repositorio.vazio());
    }

    @Test
    void deveResponderSemAbrirOsQuandoNaoHouverIntencao() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0500");
        SessaoAtendimento sessao = sessao(
                new LlmClientFake("Funcionamos de segunda a sexta, das 08h às 18h."), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Vocês abrem sábado?");

        assertEquals("Funcionamos de segunda a sexta, das 08h às 18h.", resultado.texto());
        assertTrue(resultado.ordemServico().isEmpty());
        assertTrue(repositorio.vazio());
    }

    @Test
    void deveRecusarMensagemVaziaSemChamarOLlm() {
        LlmClientFake llm = new LlmClientFake("não deveria responder");
        SessaoAtendimento sessao = sessao(llm, new OrdemServicoRepositoryFake("OS-0001"));

        assertThrows(IllegalArgumentException.class, () -> sessao.enviar(null));
        assertThrows(IllegalArgumentException.class, () -> sessao.enviar("   "));
        assertTrue(llm.chamadas().isEmpty());
    }

    @Test
    void deveIncluirContextoRecuperadoDaBaseDeConhecimentoNoPromptDoLlm() {
        BaseConhecimentoRepositoryFake baseConhecimento = new BaseConhecimentoRepositoryFake();
        baseConhecimento.salvar(DocumentoConhecimento.novo(
                "Política de socorro",
                "Atendimento",
                "O socorro no local tem taxa fixa de R$ 50,00."));
        LlmClientFake llm = new LlmClientFake("A taxa de socorro é R$ 50,00.");

        SessaoAtendimento sessao = sessao(
                llm, new OrdemServicoRepositoryFake("OS-0001"), baseConhecimento);
        sessao.enviar("Quanto custa o socorro?");

        MensagemLlm prompt = llm.ultimaChamada().getFirst();
        assertEquals(PapelMensagem.SISTEMA, prompt.papel());
        assertTrue(prompt.conteudo().contains("Base de conhecimento da MD Auto Elétrica"));
        assertTrue(prompt.conteudo().contains("Política de socorro"));
        assertTrue(prompt.conteudo().contains("taxa fixa de R$ 50,00"));
    }

    @Test
    void naoDeveIncluirContextoQuandoNaoHouverDocumentosRelevantes() {
        LlmClientFake llm = new LlmClientFake("Olá! Como posso ajudar?");

        sessao(llm, new OrdemServicoRepositoryFake("OS-0001")).enviar("Oi");

        assertFalse(llm.ultimaChamada().getFirst().conteudo().contains("Base de conhecimento"));
    }

    @Test
    void deveInformarMotivoQuandoCapacidadeDoHorarioEstourar() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0600");
        for (int cliente = 1; cliente <= 4; cliente++) {
            repositorio.salvar(ordemAtiva(cliente, "Veiculo " + cliente));
        }
        String resposta = """
                Vou registrar.
                [ABRIR_OS]
                {"clienteNome":"Ana Lima","clienteTelefone":"11 90000-0000","clienteEmail":"ana@exemplo.com","veiculo":"Onix 2020","descricaoServico":"Revisão de chicote","tipoServico":"OFICINA","formaPagamento":"PIX","valorPix":100.00,"valorCartao":110.00,"agendadoPara":"2026-12-14T10:00"}
                [/ABRIR_OS]
                """;
        SessaoAtendimento sessao = sessao(new LlmClientFake(resposta), repositorio);

        RespostaAtendimento resultado = sessao.enviar("Quero agendar segunda às 10h");

        assertTrue(resultado.ordemServico().isEmpty());
        assertTrue(resultado.texto().contains("Não foi possível abrir a OS"));
        assertTrue(resultado.texto().contains("capacidade máxima de 4 carros"));
        assertEquals(4, repositorio.listar().size());
    }

    private static SessaoAtendimento sessao(LlmClientFake llm, OrdemServicoRepositoryFake repositorio) {
        return sessao(llm, repositorio, new BaseConhecimentoRepositoryFake());
    }

    private static SessaoAtendimento sessao(LlmClientFake llm, OrdemServicoRepositoryFake repositorio,
                                            BaseConhecimentoRepositoryFake baseConhecimento) {
        return new AtendimentoService(llm,
                new AgendamentoService(repositorio, new ClienteRepositoryFake(),
                        EnviadorEmailOsFake.desabilitado()),
                baseConhecimento, CLOCK_SEGUNDA_AS_DEZ).iniciarSessao();
    }

    private static OrdemServico ordemAtiva(long clienteId, String veiculo) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico("OS-%04d".formatted(clienteId), clienteId,
                "Cliente " + clienteId, "11 99999-0000", veiculo, "Serviço",
                TipoServico.OFICINA, FormaPagamento.PIX, orcamento,
                LocalDateTime.of(2026, 12, 14, 10, 0), StatusOrdemServico.ABERTA);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
