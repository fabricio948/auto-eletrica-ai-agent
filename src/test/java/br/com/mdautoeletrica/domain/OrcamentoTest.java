package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrcamentoTest {

    private static final BigDecimal VALOR_PIX = new BigDecimal("100.00");
    private static final BigDecimal VALOR_CARTAO = new BigDecimal("110.00");

    @Test
    void deveCalcularOrcamentoDeOficinaSemTaxaDeSocorro() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA);

        assertValor("0.00", orcamento.taxaSocorro());
        assertValor("100.00", orcamento.totalPix());
        assertValor("110.00", orcamento.totalCartao());
    }

    @Test
    void deveCalcularOrcamentoDeSocorroComTaxaFixa() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO);

        assertValor("50.00", orcamento.taxaSocorro());
        assertValor("150.00", orcamento.totalPix());
        assertValor("160.00", orcamento.totalCartao());
    }

    @Test
    void deveRetornarTotalConformeFormaDePagamento() {
        Orcamento orcamento = Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO);

        assertValor("150.00", orcamento.totalPara(FormaPagamento.PIX));
        assertValor("160.00", orcamento.totalPara(FormaPagamento.CARTAO));
    }

    @Test
    void deveSomarAcrescimoDeParafusoSuporteNosTotais() {
        Orcamento orcamento = Orcamento.para(
                VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO, true);

        assertValor("120.00", orcamento.valorAcrescimoParafusoSuporte());
        assertValor("270.00", orcamento.totalPix());
        assertValor("280.00", orcamento.totalCartao());
        assertValor("270.00", orcamento.totalPara(FormaPagamento.PIX));
        assertValor("280.00", orcamento.totalPara(FormaPagamento.CARTAO));
    }

    @Test
    void naoDeveSomarAcrescimoQuandoNaoAplicavel() {
        Orcamento orcamento = Orcamento.para(
                VALOR_PIX, VALOR_CARTAO, TipoServico.SOCORRO);

        assertValor("0.00", orcamento.valorAcrescimoParafusoSuporte());
        assertValor("150.00", orcamento.totalPix());
        assertValor("160.00", orcamento.totalCartao());
    }

    @Test
    void deveAceitarValoresZerados() {
        Orcamento orcamento = Orcamento.para(BigDecimal.ZERO, BigDecimal.ZERO, TipoServico.OFICINA);

        assertValor("0.00", orcamento.totalPix());
        assertValor("0.00", orcamento.totalCartao());
    }

    @Test
    void deveRecusarValoresNulos() {
        BigDecimal taxa = BigDecimal.ZERO;

        assertThrows(NullPointerException.class, () -> new Orcamento(null, VALOR_CARTAO, taxa));
        assertThrows(NullPointerException.class, () -> new Orcamento(VALOR_PIX, null, taxa));
        assertThrows(NullPointerException.class, () -> new Orcamento(VALOR_PIX, VALOR_CARTAO, null));
        assertThrows(NullPointerException.class,
                () -> Orcamento.para(VALOR_PIX, VALOR_CARTAO, null));
        assertThrows(NullPointerException.class,
                () -> Orcamento.para(VALOR_PIX, VALOR_CARTAO, TipoServico.OFICINA).totalPara(null));
    }

    @Test
    void deveRecusarValoresNegativos() {
        BigDecimal negativo = new BigDecimal("-0.01");

        assertThrows(IllegalArgumentException.class,
                () -> new Orcamento(negativo, VALOR_CARTAO, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new Orcamento(VALOR_PIX, negativo, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new Orcamento(VALOR_PIX, VALOR_CARTAO, new BigDecimal("-1.00")));
    }

    @Test
    void deveRecusarTaxaDeSocorroDiferenteDeZeroOuCinquenta() {
        assertThrows(IllegalArgumentException.class,
                () -> new Orcamento(VALOR_PIX, VALOR_CARTAO, new BigDecimal("25.00")));
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
