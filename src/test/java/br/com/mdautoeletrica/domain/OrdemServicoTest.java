package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class OrdemServicoTest {

    private static final LocalDateTime SEGUNDA_AS_DEZ = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final BigDecimal VALOR_PIX = new BigDecimal("100.00");
    private static final BigDecimal VALOR_CARTAO = new BigDecimal("110.00");
    private static final EnderecoAtendimento ENDERECO = new EnderecoAtendimento(
            "Rua das Flores", "123", "12345-678", "Perto da praça");

    @Test
    void deveCriarOrdemServicoValida() {
        OrdemServico ordemServico = novaOrdemServico(TipoServico.OFICINA, SEGUNDA_AS_DEZ);

        assertEquals("OS-0001", ordemServico.id());
        assertEquals(1, ordemServico.clienteId());
        assertEquals("Maria Silva", ordemServico.clienteNome());
        assertEquals("Fiat Uno 2015", ordemServico.veiculo());
        assertEquals(StatusOrdemServico.ABERTA, ordemServico.status());
        assertEquals(FormaPagamento.PIX, ordemServico.formaPagamento());
        assertEquals(SEGUNDA_AS_DEZ, ordemServico.agendadoPara());
    }

    @Test
    void deveRecusarAgendamentoNoFimDeSemana() {
        LocalDateTime sabado = LocalDateTime.of(2026, 12, 12, 10, 0);

        assertThrows(IllegalArgumentException.class,
                () -> novaOrdemServico(TipoServico.OFICINA, sabado));
    }

    @Test
    void deveRecusarAgendamentoForaDoHorarioComercial() {
        LocalDateTime horaDoAlmoco = LocalDateTime.of(2026, 12, 7, 12, 30);

        assertThrows(IllegalArgumentException.class,
                () -> novaOrdemServico(TipoServico.OFICINA, horaDoAlmoco));
    }

    @Test
    void deveRecusarCamposObrigatoriosEmBranco() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA);

        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        " ", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, " ", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", " ", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", " ",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        " ", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)));
    }

    @Test
    void deveRecusarClienteIdNegativo() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA);

        assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                "OS-0001", -1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria", TipoServico.OFICINA,
                FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA));
    }

    @Test
    void deveRecusarValoresNulos() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA);

        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", null,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(NullPointerException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        null, orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(NullPointerException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, null, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(NullPointerException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, null, StatusOrdemServico.ABERTA)),
                () -> assertThrows(NullPointerException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, orcamento, SEGUNDA_AS_DEZ, null)));
    }

    @Test
    void deveExigirEnderecoNoSocorro() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.SOCORRO, FormaPagamento.PIX,
                        orcamento, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA));

        assertTrue(erro.getMessage().contains("endereço"));
    }

    @Test
    void deveIgnorarEnderecoNoAtendimentoDeOficina() {
        OrdemServico ordemServico = novaOrdemServico(TipoServico.OFICINA, SEGUNDA_AS_DEZ);

        assertNull(ordemServico.enderecoAtendimento());
    }

    @Test
    void deveRecusarAcrescimoDeParafusoSuporteForaDoSocorro() {
        Orcamento comAcrescimo = Orcamento.para(
                VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA, true);

        assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria", TipoServico.OFICINA,
                FormaPagamento.PIX, comAcrescimo, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA));
    }

    @Test
    void deveAceitarAcrescimoDeParafusoSuporteNoSocorro() {
        Orcamento comAcrescimo = Orcamento.para(
                VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO, true);

        OrdemServico ordemServico = new OrdemServico(
                "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria", TipoServico.SOCORRO,
                FormaPagamento.PIX, comAcrescimo, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA,
                ENDERECO);

        assertEquals(true, ordemServico.orcamento().acrescimoParafusoSuporte());
        assertValor("120.00", ordemServico.orcamento().valorAcrescimoParafusoSuporte());
    }

    @Test
    void deveRecusarTaxaDeSocorroIncompativelComTipoServico() {
        Orcamento comTaxa = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO);
        Orcamento semTaxa = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA);

        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Troca de bateria", TipoServico.OFICINA,
                        FormaPagamento.PIX, comTaxa, SEGUNDA_AS_DEZ, StatusOrdemServico.ABERTA)),
                () -> assertThrows(IllegalArgumentException.class, () -> new OrdemServico(
                        "OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                        "Pane seca", TipoServico.SOCORRO,
                        FormaPagamento.PIX, semTaxa, SEGUNDA_AS_DEZ,
                        StatusOrdemServico.ABERTA, ENDERECO)));
    }

    private static OrdemServico novaOrdemServico(TipoServico tipoServico, LocalDateTime agendadoPara) {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, tipoServico);
        return new OrdemServico("OS-0001", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria - Fiat Uno", tipoServico, FormaPagamento.PIX,
                orcamento, agendadoPara, StatusOrdemServico.ABERTA, ENDERECO);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
