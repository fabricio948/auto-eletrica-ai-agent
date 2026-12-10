package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import java.util.Objects;

/**
 * Caso de uso de agendamento: gera o identificador, calcula o orçamento
 * (aplicando a taxa de socorro quando o tipo de serviço exigir) e persiste
 * a Ordem de Serviço. As regras de horário comercial são validadas pelo
 * próprio domínio, no construtor de {@link OrdemServico}.
 */
public final class AgendamentoService {

    private final OrdemServicoRepository repositorio;

    public AgendamentoService(OrdemServicoRepository repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
    }

    /**
     * Registra uma nova Ordem de Serviço com status {@code ABERTA}.
     *
     * @param dados dados do cliente, serviço, pagamento e agendamento
     * @return a Ordem de Serviço criada e persistida
     * @throws IllegalArgumentException se o agendamento violar as regras de domínio
     */
    public OrdemServico agendar(DadosAgendamento dados) {
        Objects.requireNonNull(dados, "dados não podem ser nulos");

        Orcamento orcamento = Orcamento.para(
                dados.valorPix(), dados.valorCartao(), dados.tipoServico());

        OrdemServico ordemServico = new OrdemServico(
                repositorio.proximoId(),
                dados.clienteNome(),
                dados.clienteContato(),
                dados.descricaoServico(),
                dados.tipoServico(),
                dados.formaPagamento(),
                orcamento,
                dados.agendadoPara(),
                StatusOrdemServico.ABERTA);

        repositorio.salvar(ordemServico);
        return ordemServico;
    }
}
