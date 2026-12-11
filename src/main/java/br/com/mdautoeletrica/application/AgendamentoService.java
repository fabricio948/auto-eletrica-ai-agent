package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.RegrasAgendamento;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Caso de uso de agendamento: cadastra ou reaproveita o cliente, valida as
 * regras de agenda (duplicidade, limite por cliente, capacidade por horário e
 * intervalo de segurança), calcula o orçamento e persiste a Ordem de Serviço.
 *
 * <p>Após persistir a OS, dispara o e-mail de confirmação quando o envio está
 * configurado. Falha ou ausência de configuração de e-mail nunca impedem nem
 * desfazem a criação da Ordem de Serviço.</p>
 *
 * <p>O horário só é confirmado após consultar as OS ativas: horário comercial,
 * capacidade por horário e intervalo de segurança são validados pelo domínio em
 * {@link RegrasAgendamento}. Qualquer violação lança
 * {@link IllegalArgumentException} e impede a persistência da OS.</p>
 */
public final class AgendamentoService {

    private static final Logger LOG = LoggerFactory.getLogger(AgendamentoService.class);

    private final OrdemServicoRepository repositorio;
    private final ClienteRepository clientes;
    private final EnviadorEmailOs enviadorEmail;

    public AgendamentoService(OrdemServicoRepository repositorio, ClienteRepository clientes,
                              EnviadorEmailOs enviadorEmail) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
        this.clientes = Objects.requireNonNull(clientes, "clientes não pode ser nulo");
        this.enviadorEmail = Objects.requireNonNull(enviadorEmail,
                "enviadorEmail não pode ser nulo");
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
        List<OrdemServico> ativas = repositorio.listarAtivas();
        RegrasAgendamento.validar(cliente.id(), dados.veiculo(), dados.agendadoPara(), ativas);

        Orcamento orcamento = Orcamento.para(
                dados.valorPix(), dados.valorCartao(), dados.tipoServico(),
                dados.acrescimoParafusoSuporte());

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
                StatusOrdemServico.ABERTA,
                dados.enderecoAtendimento());

        repositorio.salvar(ordemServico);
        enviarConfirmacao(cliente, ordemServico);
        return ordemServico;
    }

    /** Informa se o envio de confirmação por e-mail está configurado e ativo. */
    public boolean confirmacaoPorEmailHabilitada() {
        return enviadorEmail.habilitado();
    }

    private void enviarConfirmacao(Cliente cliente, OrdemServico ordemServico) {
        if (!enviadorEmail.habilitado()) {
            LOG.info("Confirmação por e-mail desabilitada; OS {} criada sem notificação.",
                    ordemServico.id());
            return;
        }
        try {
            enviadorEmail.enviarConfirmacao(cliente, ordemServico);
        } catch (RuntimeException e) {
            LOG.warn("Falha ao enviar a confirmação por e-mail da OS {}; a OS segue criada.",
                    ordemServico.id(), e);
        }
    }

    private Cliente obterOuCriarCliente(DadosAgendamento dados) {
        return clientes.buscarPorTelefone(dados.clienteTelefone())
                .or(() -> clientes.buscarPorEmail(dados.clienteEmail()))
                .orElseGet(() -> clientes.salvar(Cliente.novo(
                        dados.clienteNome(), dados.clienteTelefone(), dados.clienteEmail())));
    }
}
