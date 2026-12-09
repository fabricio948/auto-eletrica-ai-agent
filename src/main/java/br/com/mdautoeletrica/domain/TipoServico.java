package br.com.mdautoeletrica.domain;

/**
 * Tipo de atendimento: na oficina ou socorro no local.
 * Atendimentos de socorro estão sujeitos à taxa fixa de R$ 50,00.
 */
public enum TipoServico {
    OFICINA(false),
    SOCORRO(true);

    private final boolean cobraTaxaSocorro;

    TipoServico(boolean cobraTaxaSocorro) {
        this.cobraTaxaSocorro = cobraTaxaSocorro;
    }

    public boolean cobraTaxaSocorro() {
        return cobraTaxaSocorro;
    }
}
