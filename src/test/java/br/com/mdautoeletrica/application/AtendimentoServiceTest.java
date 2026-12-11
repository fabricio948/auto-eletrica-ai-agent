package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.testutil.BaseConhecimentoRepositoryFake;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import br.com.mdautoeletrica.testutil.LlmClientFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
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
    void deveMontarPromptV2ComIdentidadeEnderecoEscopoESocorro() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("assistente virtual da MD Auto Elétrica")),
                () -> assertTrue(prompt.contains("Nunca finja ser humano")),
                () -> assertTrue(prompt.contains("Nunca peça senha, cartão, CPF")),
                () -> assertTrue(prompt.contains("Rua Liro Teles, São Mateus, SP")),
                () -> assertTrue(prompt.contains("(51) 9911-5355")),
                () -> assertTrue(prompt.contains("envio de e-mail ainda não está ativo")),
                () -> assertTrue(prompt.contains("mecânica geral, funilaria, som")),
                () -> assertTrue(prompt.contains("taxa de deslocamento de R$ 50,00")),
                () -> assertTrue(prompt.contains("bateria R$ 500,00")),
                () -> assertTrue(prompt.contains("motor de partida R$ 1.200,00")),
                () -> assertTrue(prompt.contains("alternador R$ 1.000,00")),
                () -> assertTrue(prompt.contains("correias R$ 110,00")),
                () -> assertTrue(prompt.contains("acrescente R$ 120,00")),
                () -> assertTrue(prompt.contains("\"acrescimoParafusoSuporte\": false")),
                () -> assertTrue(prompt.contains("1 ou 2 perguntas por mensagem")),
                () -> assertTrue(prompt.contains("Nome e E-mail")),
                () -> assertTrue(prompt.contains("telefone do WhatsApp")),
                () -> assertTrue(prompt.contains("2 OS ativas por cliente")),
                () -> assertTrue(prompt.contains("4 carros por horário")),
                () -> assertTrue(prompt.contains("3 horas entre agendamentos")),
                () -> assertTrue(prompt.contains("Nunca confirme um horário como reservado")),
                () -> assertTrue(prompt.contains("sugira 2 ou 3 horários alternativos")),
                () -> assertTrue(prompt.contains("Rua, Número e CEP")),
                () -> assertTrue(prompt.contains("não faz guincho/reboque")),
                () -> assertTrue(prompt.contains("não indica guincho")),
                () -> assertTrue(prompt.contains("apenas com peça nova")),
                () -> assertTrue(prompt.contains("metade do novo")),
                () -> assertTrue(prompt.contains("3 horas antes")),
                () -> assertTrue(prompt.contains("1h30")),
                () -> assertTrue(prompt.contains("30 minutos antes")),
                () -> assertTrue(prompt.contains("\"enderecoAtendimento\"")),
                () -> assertTrue(prompt.contains("\"clienteEmail\"")),
                () -> assertTrue(prompt.contains("\"veiculo\"")),
                () -> assertTrue(prompt.contains("cheiro de queimado")),
                () -> assertTrue(prompt.contains("resumo interno estruturado")),
                () -> assertTrue(prompt.contains("loja ABERTA")),
                () -> assertTrue(prompt.contains("Data e hora atuais: 2026-12-14T10:00")),
                () -> assertTrue(prompt.contains("[ABRIR_OS]")));
    }

    @Test
    void deveIncluirParcelamentoDoCartaoELimiteDeJurosNoPrompt() {
        String prompt = service(new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"))
                .promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("Pix é à vista e sem juros")),
                () -> assertTrue(prompt.contains("até 5x sem juros")),
                () -> assertTrue(prompt.contains("acima de 5x há cobrança de juros")),
                () -> assertTrue(prompt.contains("24%")),
                () -> assertTrue(prompt.contains("confirmada com a equipe/sistema")),
                () -> assertTrue(prompt.contains("Nunca invente valores fechados")));
    }

    @Test
    void deveIncluirServicosAtendidosEPerguntasDeHistoricoNoPrompt() {
        String prompt = service(new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"))
                .promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("revisão de chicote elétrico")),
                () -> assertTrue(prompt.contains("configuração de módulo")),
                () -> assertTrue(prompt.contains("coluna elétrica de direção")),
                () -> assertTrue(prompt.contains("ar-condicionado")),
                () -> assertTrue(prompt.contains("já apresentou esse defeito antes")),
                () -> assertTrue(prompt.contains("o que foi feito")),
                () -> assertTrue(prompt.contains("outra oficina pelo mesmo problema")));
    }

    @Test
    void deveIncluirCamposDoResumoInternoNoPrompt() {
        String prompt = service(new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"))
                .promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("Motivo")),
                () -> assertTrue(prompt.contains("Cliente")),
                () -> assertTrue(prompt.contains("Veículo")),
                () -> assertTrue(prompt.contains("Problema")),
                () -> assertTrue(prompt.contains("Situação")),
                () -> assertTrue(prompt.contains("Observações")));
    }

    @Test
    void deveIncluirProximosDiasUteisSemFinsDeSemanaNoPrompt() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("Próximos dias úteis")),
                () -> assertTrue(prompt.contains(
                        "segunda-feira, 14/12/2026 (2026-12-14) (hoje)")),
                () -> assertTrue(prompt.contains("terça-feira, 15/12/2026 (2026-12-15)")),
                () -> assertTrue(prompt.contains("sexta-feira, 18/12/2026 (2026-12-18)")),
                () -> assertTrue(prompt.contains("segunda-feira, 21/12/2026 (2026-12-21)")),
                () -> assertFalse(prompt.contains("sábado, 19/12/2026")),
                () -> assertFalse(prompt.contains("domingo, 20/12/2026")));
    }

    @Test
    void deveComecarListaDeDiasUteisNaProximaAberturaQuandoFechado() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-19T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 19, 10, 0));

        assertAll(
                () -> assertTrue(prompt.contains("segunda-feira, 21/12/2026 (2026-12-21)")),
                () -> assertFalse(prompt.contains("sábado, 19/12/2026")),
                () -> assertFalse(prompt.contains("domingo, 20/12/2026")));
    }

    @Test
    void deveInformarFechamentoNoAlmocoEProximaAberturaNoPrompt() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 14, 12, 30));

        assertTrue(prompt.contains("loja FECHADA"));
        assertTrue(prompt.contains("reabre em 14/12/2026 às 13:30"));
    }

    @Test
    void deveInformarReaberturaNaSegundaQuandoFechadoNoFimDeSemana() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-19T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 19, 10, 0));

        assertTrue(prompt.contains("loja FECHADA"));
        assertTrue(prompt.contains("reabre em 21/12/2026 às 08:00"));
    }

    @Test
    void deveUsarClockInjetadoNaMontagemDoPrompt() {
        AtendimentoService service = service(
                new LlmClientFake("ok"), clockEm("2026-12-14T13:00:00Z"));

        String prompt = service.promptSistema();

        assertTrue(prompt.contains("loja ABERTA"));
        assertTrue(prompt.contains("Data e hora atuais: 2026-12-14T10:00"));
    }

    @Test
    void deveRecusarDataHoraNulaNaMontagemDoPrompt() {
        AtendimentoService service = service(new LlmClientFake("ok"), Clock.systemUTC());

        assertThrows(NullPointerException.class, () -> service.promptSistema(null));
    }

    @Test
    void deveRecusarDependenciasNulas() {
        LlmClient llm = new LlmClientFake("ok");
        AgendamentoService agendamento = new AgendamentoService(
                new OrdemServicoRepositoryFake("OS-0001"), new ClienteRepositoryFake(),
                EnviadorEmailOsFake.desabilitado());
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

    @Test
    void deveInformarConfirmacaoPorEmailNoPromptQuandoEnvioAtivo() {
        AgendamentoService agendamento = new AgendamentoService(
                new OrdemServicoRepositoryFake("OS-0001"), new ClienteRepositoryFake(),
                EnviadorEmailOsFake.ativo());
        AtendimentoService service = new AtendimentoService(
                new LlmClientFake("ok"), agendamento, new BaseConhecimentoRepositoryFake(),
                clockEm("2026-12-14T13:00:00Z"));

        String prompt = service.promptSistema(LocalDateTime.of(2026, 12, 14, 10, 0));

        assertTrue(prompt.contains("e-mail de confirmação"));
        assertFalse(prompt.contains("ainda não está ativo"));
    }

    private static AtendimentoService service(LlmClient llm, Clock clock) {
        return new AtendimentoService(
                llm, new AgendamentoService(
                        new OrdemServicoRepositoryFake("OS-0001"), new ClienteRepositoryFake(),
                        EnviadorEmailOsFake.desabilitado()),
                new BaseConhecimentoRepositoryFake(), clock);
    }

    private static Clock clockEm(String instanteUtc) {
        return Clock.fixed(Instant.parse(instanteUtc), FUSO_BRASILIA);
    }
}
