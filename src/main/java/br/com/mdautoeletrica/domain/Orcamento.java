package br.com.mdautoeletrica.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Orçamento imutável com os valores base de Pix e Cartão e a taxa de socorro
 * aplicada ao atendimento. A taxa é zero em atendimentos de oficina e
 * R$ 50,00 em atendimentos de socorro.
 */
public record Orcamento(BigDecimal valorPix, BigDecimal valorCartao, BigDecimal taxaSocorro) {

    public static final BigDecimal TAXA_SOCORRO = new BigDecimal("50.00");

    public Orcamento {
        valorPix = validarNaoNegativo(valorPix, "valorPix");
        valorCartao = validarNaoNegativo(valorCartao, "valorCartao");
        taxaSocorro = validarNaoNegativo(taxaSocorro, "taxaSocorro");
        if (taxaSocorro.signum() != 0 && taxaSocorro.compareTo(TAXA_SOCORRO) != 0) {
            throw new IllegalArgumentException(
                    "taxaSocorro deve ser zero ou " + TAXA_SOCORRO + ": " + taxaSocorro);
        }
    }

    /**
     * Cria um orçamento aplicando a taxa de socorro conforme o tipo de serviço.
     */
    public static Orcamento para(BigDecimal valorPix, BigDecimal valorCartao, TipoServico tipoServico) {
        Objects.requireNonNull(tipoServico, "tipoServico não pode ser nulo");
        BigDecimal taxa = tipoServico.cobraTaxaSocorro() ? TAXA_SOCORRO : BigDecimal.ZERO;
        return new Orcamento(valorPix, valorCartao, taxa);
    }

    public BigDecimal totalPix() {
        return valorPix.add(taxaSocorro);
    }

    public BigDecimal totalCartao() {
        return valorCartao.add(taxaSocorro);
    }

    public BigDecimal totalPara(FormaPagamento formaPagamento) {
        Objects.requireNonNull(formaPagamento, "formaPagamento não pode ser nulo");
        return switch (formaPagamento) {
            case PIX -> totalPix();
            case CARTAO -> totalCartao();
        };
    }

    private static BigDecimal validarNaoNegativo(BigDecimal valor, String campo) {
        Objects.requireNonNull(valor, campo + " não pode ser nulo");
        if (valor.signum() < 0) {
            throw new IllegalArgumentException(campo + " não pode ser negativo: " + valor);
        }
        return valor;
    }
}
