package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.TipoServico;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de entrada para agendar uma Ordem de Serviço.
 * O identificador da OS, o vínculo do cliente, o status inicial e o orçamento
 * são derivados pelo caso de uso.
 *
 * <p>O acréscimo por troca de parafuso ou suporte é opcional e só se aplica a
 * atendimentos de socorro; os valores Pix/Cartão representam apenas o valor
 * base do serviço, sem a taxa de deslocamento nem o acréscimo.</p>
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
        LocalDateTime agendadoPara,
        boolean acrescimoParafusoSuporte) {

    /** Mantém compatibilidade para agendamentos sem acréscimo de parafuso/suporte. */
    public DadosAgendamento(String clienteNome, String clienteTelefone, String clienteEmail,
                            String veiculo, String descricaoServico, TipoServico tipoServico,
                            FormaPagamento formaPagamento, BigDecimal valorPix,
                            BigDecimal valorCartao, LocalDateTime agendadoPara) {
        this(clienteNome, clienteTelefone, clienteEmail, veiculo, descricaoServico,
                tipoServico, formaPagamento, valorPix, valorCartao, agendadoPara, false);
    }
}
