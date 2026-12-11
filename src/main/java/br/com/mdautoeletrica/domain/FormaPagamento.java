package br.com.mdautoeletrica.domain;

/**
 * Formas de pagamento aceitas pela MD Auto Elétrica, com a condição comercial
 * de cada uma. Pix é à vista e sem juros; o cartão segue a regra de
 * parcelamento definida para o atendimento.
 */
public enum FormaPagamento {
    PIX("Pix", "à vista, sem juros"),
    CARTAO("Cartão", "em até 5x sem juros; acima de 5x com juros "
            + "(taxa confirmada pela equipe)");

    private final String descricao;
    private final String condicao;

    FormaPagamento(String descricao, String condicao) {
        this.descricao = descricao;
        this.condicao = condicao;
    }

    public String descricao() {
        return descricao;
    }

    public String condicao() {
        return condicao;
    }
}
