package br.com.mdautoeletrica.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Orçamento imutável com os valores base de Pix e Cartão, a taxa de socorro
 * aplicada ao atendimento e o eventual acréscimo por troca de parafuso ou
 * suporte. A taxa é zero em atendimentos de oficina e R$ 50,00 em atendimentos
 * de socorro; o acréscimo é fixo em R$ 120,00 quando aplicável.
 */
public record Orcamento(BigDecimal valorPix, BigDecimal valorCartao, BigDecimal taxaSocorro,
                        boolean acrescimoParafusoSuporte) {

    public static final BigDecimal TAXA_SOCORRO = ItemSocorro.TAXA_DESLOCAMENTO;
    public static final BigDecimal ACRESCIMO_PARAFUSO_SUPORTE =
            ItemSocorro.ACRESCIMO_PARAFUSO_SUPORTE;

    /** Mantém compatibilidade para orçamentos sem o acréscimo de parafuso/suporte. */
    public Orcamento(BigDecimal valorPix, BigDecimal valorCartao, BigDecimal taxaSocorro) {
        this(valorPix, valorCartao, taxaSocorro, false);
    }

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
    public static Orcamento para(BigDecimal valorPix, BigDecimal valorCartao,
                                 TipoServico tipoServico) {
        return para(valorPix, valorCartao, tipoServico, false);
    }

    /**
     * Cria um orçamento com a taxa de socorro e o eventual acréscimo por troca
     * de parafuso ou suporte.
     */
    public static Orcamento para(BigDecimal valorPix, BigDecimal valorCartao,
                                 TipoServico tipoServico, boolean acrescimoParafusoSuporte) {
        Objects.requireNonNull(tipoServico, "tipoServico não pode ser nulo");
        BigDecimal taxa = tipoServico.cobraTaxaSocorro() ? TAXA_SOCORRO : BigDecimal.ZERO;
        return new Orcamento(valorPix, valorCartao, taxa, acrescimoParafusoSuporte);
    }

    public BigDecimal valorAcrescimoParafusoSuporte() {
        return acrescimoParafusoSuporte ? ACRESCIMO_PARAFUSO_SUPORTE : BigDecimal.ZERO;
    }

    public BigDecimal totalPix() {
        return valorPix.add(taxaSocorro).add(valorAcrescimoParafusoSuporte());
    }

    public BigDecimal totalCartao() {
        return valorCartao.add(taxaSocorro).add(valorAcrescimoParafusoSuporte());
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
