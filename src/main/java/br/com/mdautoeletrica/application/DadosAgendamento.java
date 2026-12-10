package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.TipoServico;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada para agendar uma Ordem de Serviço.
 * O identificador da OS, o vínculo do cliente, o status inicial e o orçamento
 * são derivados pelo caso de uso.
 */
public record DadosAgendamento(
        String clienteNome,
        String clienteTelefone,
        String clienteEmail,
        String veiculo,
        String descricaoServico,
        TipoServico tipoServico,
        FormaPagamento formaPagamento,
        BigDecimal valorPix,
        BigDecimal valorCartao,
        LocalDateTime agendadoPara) {
}
