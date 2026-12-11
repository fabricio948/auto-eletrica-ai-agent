package br.com.mdautoeletrica.domain;

import java.math.BigDecimal;

/**
 * Itens de referência para atendimento na rua (SOCORRO), com valores de peça
 * nova. Os totais somam a taxa fixa de deslocamento e, quando aplicável, o
 * acréscimo por troca de parafuso ou suporte.
 */
public enum ItemSocorro {
    BATERIA("Bateria nova", "500.00"),
    MOTOR_DE_PARTIDA("Motor de partida novo", "1200.00"),
    ALTERNADOR("Alternador novo", "1000.00"),
    CORREIAS("Correias novas", "110.00");

    /** Taxa fixa de deslocamento do atendimento de socorro. */
    public static final BigDecimal TAXA_DESLOCAMENTO = new BigDecimal("50.00");

    /** Acréscimo por troca de parafuso ou suporte do item. */
    public static final BigDecimal ACRESCIMO_PARAFUSO_SUPORTE = new BigDecimal("120.00");

    private final String descricao;
    private final BigDecimal valorReferencia;

    ItemSocorro(String descricao, String valorReferencia) {
        this.descricao = descricao;
        this.valorReferencia = new BigDecimal(valorReferencia);
    }

    public String descricao() {
        return descricao;
    }

    public BigDecimal valorReferencia() {
        return valorReferencia;
    }

    /** Valor de referência da peça nova + taxa de deslocamento. */
    public BigDecimal totalComDeslocamento() {
        return valorReferencia.add(TAXA_DESLOCAMENTO);
    }

    /** Valor de referência + deslocamento + acréscimo de parafuso/suporte. */
    public BigDecimal totalComDeslocamentoEAcrescimo() {
        return totalComDeslocamento().add(ACRESCIMO_PARAFUSO_SUPORTE);
    }
}
