package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegrasAgendamentoTest {

    private static final LocalDateTime OITO = LocalDateTime.of(2026, 12, 7, 8, 0);
    private static final LocalDateTime DEZ = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final LocalDateTime ONZE_E_MEIA = LocalDateTime.of(2026, 12, 7, 11, 30);
    private static final LocalDateTime QUINZE = LocalDateTime.of(2026, 12, 7, 15, 0);

    @Test
    void deveBloquearMesmoClienteEVeiculoComOsAtiva() {
        List<OrdemServico> ativas = List.of(osAtiva(7, "Fiat Uno 2015", DEZ));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> RegrasAgendamento.validar(7, "fiat uno 2015", QUINZE, ativas));

        assertTrue(erro.getMessage().contains("cliente e veículo"));
    }

    @Test
    void devePermitirSegundoVeiculoDiferenteDoMesmoCliente() {
        List<OrdemServico> ativas = List.of(osAtiva(7, "Fiat Uno 2015", DEZ));

        assertDoesNotThrow(() -> RegrasAgendamento.validar(7, "Gol 2018", QUINZE, ativas));
    }

    @Test
    void deveBloquearAcimaDeDuasOsAtivasDoMesmoCliente() {
        List<OrdemServico> ativas = List.of(
                osAtiva(7, "Fiat Uno 2015", OITO),
                osAtiva(7, "Gol 2018", ONZE_E_MEIA));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> RegrasAgendamento.validar(7, "Civic 2021", QUINZE, ativas));

        assertTrue(erro.getMessage().contains("limite de 2 OS ativas"));
    }

    @Test
    void deveBloquearQuandoCapacidadeDoHorarioForAtingida() {
        List<OrdemServico> ativas = List.of(
                osAtiva(1, "Veiculo 1", DEZ),
                osAtiva(2, "Veiculo 2", DEZ),
                osAtiva(3, "Veiculo 3", DEZ),
                osAtiva(4, "Veiculo 4", DEZ));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> RegrasAgendamento.validar(5, "Veiculo 5", DEZ, ativas));

        assertTrue(erro.getMessage().contains("capacidade máxima de 4 carros"));
    }

    @Test
    void devePermitirQuartoCarroNoMesmoHorario() {
        List<OrdemServico> ativas = List.of(
                osAtiva(1, "Veiculo 1", DEZ),
                osAtiva(2, "Veiculo 2", DEZ),
                osAtiva(3, "Veiculo 3", DEZ));

        assertDoesNotThrow(() -> RegrasAgendamento.validar(4, "Veiculo 4", DEZ, ativas));
    }

    @Test
    void deveBloquearIntervaloMenorQueTresHoras() {
        List<OrdemServico> ativas = List.of(osAtiva(1, "Fiat Uno", DEZ));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> RegrasAgendamento.validar(2, "Gol", DEZ.plusHours(1), ativas));

        assertTrue(erro.getMessage().contains("3 horas"));
    }

    @Test
    void devePermitirIntervaloExatamenteDeTresHoras() {
        List<OrdemServico> ativas = List.of(osAtiva(1, "Fiat Uno", OITO));

        assertDoesNotThrow(() -> RegrasAgendamento.validar(2, "Gol", OITO.plusHours(3), ativas));
    }

    @Test
    void deveIgnorarOrdensInativas() {
        List<OrdemServico> existentes = List.of(
                os(1, "Fiat Uno", DEZ, StatusOrdemServico.CONCLUIDA),
                os(2, "Gol", DEZ, StatusOrdemServico.CANCELADA));

        assertDoesNotThrow(() -> RegrasAgendamento.validar(3, "Onix", DEZ.plusHours(1), existentes));
    }

    @Test
    void deveRecusarHorarioForaDoComercial() {
        LocalDateTime almoco = LocalDateTime.of(2026, 12, 7, 12, 30);
        LocalDateTime sabado = LocalDateTime.of(2026, 12, 12, 10, 0);

        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> RegrasAgendamento.validar(1, "Fiat Uno", almoco, List.of())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> RegrasAgendamento.validar(1, "Fiat Uno", sabado, List.of())));
    }

    @Test
    void deveRecusarValoresNulosOuNegativos() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> RegrasAgendamento.validar(1, null, DEZ, List.of())),
                () -> assertThrows(NullPointerException.class,
                        () -> RegrasAgendamento.validar(1, "Fiat Uno", null, List.of())),
                () -> assertThrows(NullPointerException.class,
                        () -> RegrasAgendamento.validar(1, "Fiat Uno", DEZ, null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> RegrasAgendamento.validar(-1, "Fiat Uno", DEZ, List.of())));
    }

    @Test
    void deveRetornarDisponivelQuandoHorarioEstiverLivre() {
        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(DEZ, List.of());

        assertTrue(disponibilidade.estaDisponivel());
        assertFalse(disponibilidade.estaIndisponivel());
        assertTrue(disponibilidade.motivo().isEmpty());
    }

    @Test
    void deveRetornarMotivoQuandoHorarioForaDoComercial() {
        LocalDateTime almoco = LocalDateTime.of(2026, 12, 7, 12, 30);

        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(almoco, List.of());

        assertTrue(disponibilidade.estaIndisponivel());
        assertTrue(disponibilidade.motivo().orElseThrow().contains("horário comercial"));
    }

    @Test
    void deveRetornarMotivoQuandoCapacidadeEstiverAtingida() {
        List<OrdemServico> ativas = List.of(
                osAtiva(1, "Veiculo 1", DEZ),
                osAtiva(2, "Veiculo 2", DEZ),
                osAtiva(3, "Veiculo 3", DEZ),
                osAtiva(4, "Veiculo 4", DEZ));

        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(DEZ, ativas);

        assertTrue(disponibilidade.estaIndisponivel());
        assertTrue(disponibilidade.motivo().orElseThrow()
                .contains("capacidade máxima de 4 carros"));
    }

    @Test
    void deveRetornarMotivoQuandoIntervaloForMenorQueTresHoras() {
        List<OrdemServico> ativas = List.of(osAtiva(1, "Fiat Uno", DEZ));

        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(DEZ.plusHours(1), ativas);

        assertTrue(disponibilidade.estaIndisponivel());
        assertTrue(disponibilidade.motivo().orElseThrow().contains("3 horas"));
    }

    @Test
    void deveRetornarDisponivelComQuartoCarroNoMesmoHorario() {
        List<OrdemServico> ativas = List.of(
                osAtiva(1, "Veiculo 1", DEZ),
                osAtiva(2, "Veiculo 2", DEZ),
                osAtiva(3, "Veiculo 3", DEZ));

        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(DEZ, ativas);

        assertTrue(disponibilidade.estaDisponivel());
    }

    @Test
    void deveRetornarDisponivelComIntervaloExatamenteDeTresHoras() {
        List<OrdemServico> ativas = List.of(osAtiva(1, "Fiat Uno", OITO));

        DisponibilidadeAgenda disponibilidade =
                RegrasAgendamento.verificarDisponibilidade(OITO.plusHours(3), ativas);

        assertTrue(disponibilidade.estaDisponivel());
    }

    @Test
    void deveRecusarEntradaNulaNaVerificacaoDeDisponibilidade() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> RegrasAgendamento.verificarDisponibilidade(null, List.of())),
                () -> assertThrows(NullPointerException.class,
                        () -> RegrasAgendamento.verificarDisponibilidade(DEZ, null)));
    }

    @Test
    void deveRecusarMotivoVazioNaDisponibilidade() {
        assertThrows(IllegalArgumentException.class,
                () -> DisponibilidadeAgenda.indisponivel("  "));
    }

    private static OrdemServico osAtiva(long clienteId, String veiculo, LocalDateTime horario) {
        return os(clienteId, veiculo, horario, StatusOrdemServico.ABERTA);
    }

    private static OrdemServico os(long clienteId, String veiculo, LocalDateTime horario,
                                   StatusOrdemServico status) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico("OS-0001", clienteId, "Cliente " + clienteId,
                "11 99999-0000", veiculo, "Serviço", TipoServico.OFICINA,
                FormaPagamento.PIX, orcamento, horario, status);
    }
}
