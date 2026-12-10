package br.com.mdautoeletrica.domain;

/**
 * Estados possíveis de uma Ordem de Serviço.
 */
public enum StatusOrdemServico {
    ABERTA,
    EM_ANDAMENTO,
    CONCLUIDA,
    CANCELADA;

    /** Indica se a OS ainda ocupa agenda e capacidade da oficina. */
    public boolean estaAtiva() {
        return this == ABERTA || this == EM_ANDAMENTO;
    }
}
