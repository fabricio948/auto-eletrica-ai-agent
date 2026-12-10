package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.RegrasAgendamento;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import java.util.Objects;

/**
 * Caso de uso de agendamento: cadastra ou reaproveita o cliente, valida as
 * regras de agenda (duplicidade, limite por cliente, capacidade por horário e
 * intervalo de segurança), calcula o orçamento e persiste a Ordem de Serviço.
 *
 * <p>O horário comercial é validado pelo próprio domínio, tanto em
 * {@link RegrasAgendamento} quanto no construtor de {@link OrdemServico}.</p>
 */
public final class AgendamentoService {

    private final OrdemServicoRepository repositorio;
    private final ClienteRepository clientes;

    public AgendamentoService(OrdemServicoRepository repositorio, ClienteRepository clientes) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
        this.clientes = Objects.requireNonNull(clientes, "clientes não pode ser nulo");
    }

    /**
     * Registra uma nova Ordem de Serviço com status {@code ABERTA}.
     *
     * @param dados dados do cliente, veículo, serviço, pagamento e agendamento
     * @return a Ordem de Serviço criada e persistida
     * @throws IllegalArgumentException se o agendamento violar as regras de domínio
     */
    public OrdemServico agendar(DadosAgendamento dados) {
        Objects.requireNonNull(dados, "dados não podem ser nulos");

        Cliente cliente = obterOuCriarCliente(dados);
        RegrasAgendamento.validar(
                cliente.id(), dados.veiculo(), dados.agendadoPara(), repositorio.listarAtivas());

        Orcamento orcamento = Orcamento.para(
                dados.valorPix(), dados.valorCartao(), dados.tipoServico());

        OrdemServico ordemServico = new OrdemServico(
                repositorio.proximoId(),
                cliente.id(),
                cliente.nome(),
                cliente.telefone(),
                dados.veiculo(),
                dados.descricaoServico(),
                dados.tipoServico(),
                dados.formaPagamento(),
                orcamento,
                dados.agendadoPara(),
                StatusOrdemServico.ABERTA);

        repositorio.salvar(ordemServico);
        return ordemServico;
    }

    private Cliente obterOuCriarCliente(DadosAgendamento dados) {
        return clientes.buscarPorTelefone(dados.clienteTelefone())
                .or(() -> clientes.buscarPorEmail(dados.clienteEmail()))
                .orElseGet(() -> clientes.salvar(Cliente.novo(
                        dados.clienteNome(), dados.clienteTelefone(), dados.clienteEmail())));
    }
}
