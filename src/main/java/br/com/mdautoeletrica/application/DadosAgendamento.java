package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.EnderecoAtendimento;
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
 * base do serviço, sem a taxa de deslocamento nem o acréscimo. O endereço de
 * atendimento é obrigatório em {@link TipoServico#SOCORRO} e ignorado em
 * {@link TipoServico#OFICINA}.</p>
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
        boolean acrescimoParafusoSuporte,
        EnderecoAtendimento enderecoAtendimento) {

    /**
     * Retorna uma cópia com o telefone substituído. Usado para aproveitar o
     * número recebido no WhatsApp no cadastro/identificação do cliente.
     */
    public DadosAgendamento comTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            return this;
        }
        return new DadosAgendamento(clienteNome, telefone.strip(), clienteEmail, veiculo,
                descricaoServico, tipoServico, formaPagamento, valorPix, valorCartao,
                agendadoPara, acrescimoParafusoSuporte, enderecoAtendimento);
    }

    /** Mantém compatibilidade para agendamentos sem endereço (oficina). */
    public DadosAgendamento(String clienteNome, String clienteTelefone, String clienteEmail,
                            String veiculo, String descricaoServico, TipoServico tipoServico,
                            FormaPagamento formaPagamento, BigDecimal valorPix,
                            BigDecimal valorCartao, LocalDateTime agendadoPara,
                            boolean acrescimoParafusoSuporte) {
        this(clienteNome, clienteTelefone, clienteEmail, veiculo, descricaoServico,
                tipoServico, formaPagamento, valorPix, valorCartao, agendadoPara,
                acrescimoParafusoSuporte, null);
    }

    /** Mantém compatibilidade para agendamentos sem acréscimo nem endereço. */
    public DadosAgendamento(String clienteNome, String clienteTelefone, String clienteEmail,
                            String veiculo, String descricaoServico, TipoServico tipoServico,
                            FormaPagamento formaPagamento, BigDecimal valorPix,
                            BigDecimal valorCartao, LocalDateTime agendadoPara) {
        this(clienteNome, clienteTelefone, clienteEmail, veiculo, descricaoServico,
                tipoServico, formaPagamento, valorPix, valorCartao, agendadoPara, false, null);
    }
}
