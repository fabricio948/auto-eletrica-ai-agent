package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.EnderecoAtendimento;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class AgendamentoServiceTest {

    private static final LocalDateTime SEGUNDA_AS_DEZ = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final String TELEFONE = "11 99999-0000";
    private static final String EMAIL = "maria@exemplo.com";
    private static final EnderecoAtendimento ENDERECO = new EnderecoAtendimento(
            "Rua das Flores", "123", "12345-678", "Perto da praça");

    @Test
    void deveAgendarOrdemServicoDeOficinaSemTaxaDeSocorro() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0042");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), new EnviadorEmailOsFake());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals("OS-0042", ordemServico.id());
        assertTrue(ordemServico.clienteId() > 0);
        assertEquals("Maria Silva", ordemServico.clienteNome());
        assertEquals(TELEFONE, ordemServico.clienteContato());
        assertEquals("Fiat Uno 2015", ordemServico.veiculo());
        assertEquals(StatusOrdemServico.ABERTA, ordemServico.status());
        assertEquals(TipoServico.OFICINA, ordemServico.tipoServico());
        assertValor("0.00", ordemServico.orcamento().taxaSocorro());
        assertValor("100.00", ordemServico.orcamento().totalPix());
        assertValor("110.00", ordemServico.orcamento().totalCartao());
        assertEquals(ordemServico, repositorio.salvas().get("OS-0042"));
    }

    @Test
    void deveAgendarSocorroComTaxaFixaDeCinquenta() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0043");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), new EnviadorEmailOsFake());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.SOCORRO, SEGUNDA_AS_DEZ));

        assertValor("50.00", ordemServico.orcamento().taxaSocorro());
        assertValor("150.00", ordemServico.orcamento().totalPix());
        assertValor("160.00", ordemServico.orcamento().totalCartao());
        assertEquals(ordemServico, repositorio.salvas().get("OS-0043"));
    }

    @Test
    void deveSomarDeslocamentoEAcrescimoNoAgendamentoDeSocorro() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0055");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), new EnviadorEmailOsFake());
        DadosAgendamento dados = new DadosAgendamento(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015", "Troca de bateria",
                TipoServico.SOCORRO, FormaPagamento.PIX,
                new BigDecimal("500.00"), new BigDecimal("520.00"), SEGUNDA_AS_DEZ,
                true, ENDERECO);

        OrdemServico ordemServico = service.agendar(dados);

        assertValor("50.00", ordemServico.orcamento().taxaSocorro());
        assertValor("120.00", ordemServico.orcamento().valorAcrescimoParafusoSuporte());
        assertValor("670.00", ordemServico.orcamento().totalPix());
        assertValor("690.00", ordemServico.orcamento().totalCartao());
        assertEquals(ENDERECO, ordemServico.enderecoAtendimento());
    }

    @Test
    void deveBloquearSocorroSemEnderecoSemPersistir() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0056");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), new EnviadorEmailOsFake());
        DadosAgendamento dados = new DadosAgendamento(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015", "Troca de bateria",
                TipoServico.SOCORRO, FormaPagamento.PIX,
                new BigDecimal("500.00"), new BigDecimal("520.00"), SEGUNDA_AS_DEZ);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados));

        assertTrue(erro.getMessage().contains("endereço"));
        assertTrue(repositorio.vazio());
    }

    @Test
    void deveRecusarAgendamentoForaDoHorarioComercialSemPersistir() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0044");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), new EnviadorEmailOsFake());
        LocalDateTime sabado = LocalDateTime.of(2026, 12, 12, 10, 0);

        assertThrows(IllegalArgumentException.class, () -> service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, sabado)));
        assertTrue(repositorio.salvas().isEmpty());
    }

    @Test
    void deveCadastrarClienteNovoNoAgendamento() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0045");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals(1, clientes.clientes().size());
        Cliente cliente = clientes.clientes().getFirst();
        assertEquals(ordemServico.clienteId(), cliente.id());
        assertEquals("Maria Silva", cliente.nome());
        assertEquals(TELEFONE, cliente.telefone());
        assertEquals(EMAIL, cliente.email());
    }

    @Test
    void deveReaproveitarClienteExistentePorTelefone() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0046");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        clientes.salvar(new Cliente(7, "Maria Silva", TELEFONE, "outro@exemplo.com"));
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria S.", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals(7, ordemServico.clienteId());
        assertEquals("Maria Silva", ordemServico.clienteNome());
        assertEquals(1, clientes.clientes().size());
    }

    @Test
    void deveReaproveitarClienteExistentePorEmail() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0047");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        clientes.salvar(new Cliente(9, "Maria Silva", "11 98888-7777", EMAIL));
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria", "11 97777-6666", EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals(9, ordemServico.clienteId());
        assertEquals(1, clientes.clientes().size());
    }

    @Test
    void deveBloquearMesmoClienteEVeiculoComOsAtiva() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0048");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        clientes.salvar(new Cliente(7, "Maria Silva", TELEFONE, EMAIL));
        repositorio.salvar(ordemAtiva("OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_DEZ));
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Maria Silva", TELEFONE, EMAIL, "fiat uno 2015",
                        TipoServico.OFICINA, LocalDateTime.of(2026, 12, 7, 14, 0))));

        assertTrue(erro.getMessage().contains("cliente e veículo"));
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    void deveBloquearAcimaDeDuasOsAtivasPorCliente() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0049");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        clientes.salvar(new Cliente(7, "Maria Silva", TELEFONE, EMAIL));
        repositorio.salvar(ordemAtiva(
                "OS-0001", 7, "Fiat Uno", LocalDateTime.of(2026, 12, 7, 8, 0)));
        repositorio.salvar(ordemAtiva(
                "OS-0002", 7, "Gol", LocalDateTime.of(2026, 12, 7, 11, 30)));
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Maria Silva", TELEFONE, EMAIL, "Civic",
                        TipoServico.OFICINA, LocalDateTime.of(2026, 12, 7, 15, 0))));

        assertTrue(erro.getMessage().contains("limite de 2 OS ativas"));
        assertEquals(2, repositorio.listar().size());
    }

    @Test
    void deveBloquearQuandoJaExistemQuatroCarrosNoMesmoHorario() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0050");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        for (int cliente = 1; cliente <= 4; cliente++) {
            repositorio.salvar(ordemAtiva(
                    "OS-000" + cliente, cliente, "Veiculo " + cliente, SEGUNDA_AS_DEZ));
        }
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Novo Cliente", "11 90000-0000", "novo@exemplo.com",
                        "Onix", TipoServico.OFICINA, SEGUNDA_AS_DEZ)));

        assertTrue(erro.getMessage().contains("capacidade máxima de 4 carros"));
        assertEquals(4, repositorio.listar().size());
    }

    @Test
    void deveBloquearHorarioAMenosDeTresHorasDeOutroAgendamento() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0051");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        repositorio.salvar(ordemAtiva("OS-0001", 1, "Fiat Uno", SEGUNDA_AS_DEZ));
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Novo Cliente", "11 90000-0000", "novo@exemplo.com",
                        "Onix", TipoServico.OFICINA, LocalDateTime.of(2026, 12, 7, 11, 0))));

        assertTrue(erro.getMessage().contains("3 horas"));
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    void deveRecusarDadosOuDependenciaNulos() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0001");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        AgendamentoService service = new AgendamentoService(repositorio, clientes, new EnviadorEmailOsFake());

        assertThrows(NullPointerException.class, () -> service.agendar(null));
        assertThrows(NullPointerException.class,
                () -> new AgendamentoService(null, clientes, new EnviadorEmailOsFake()));
        assertThrows(NullPointerException.class,
                () -> new AgendamentoService(repositorio, null, new EnviadorEmailOsFake()));
        assertThrows(NullPointerException.class,
                () -> new AgendamentoService(repositorio, clientes, null));
    }

    @Test
    void deveEnviarConfirmacaoPorEmailAoAbrirOrdemServico() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0052");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        EnviadorEmailOsFake enviador = new EnviadorEmailOsFake();
        AgendamentoService service = new AgendamentoService(repositorio, clientes, enviador);

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertTrue(service.confirmacaoPorEmailHabilitada());
        assertEquals(1, enviador.enviadas().size());
        EnviadorEmailOsFake.Confirmacao confirmacao = enviador.enviadas().getFirst();
        assertEquals(EMAIL, confirmacao.cliente().email());
        assertEquals(ordemServico, confirmacao.ordemServico());
        assertEquals(ordemServico, repositorio.salvas().get("OS-0052"));
    }

    @Test
    void deveManterOrdemServicoQuandoEnvioDeEmailFalha() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0053");
        AgendamentoService service = new AgendamentoService(
                repositorio, new ClienteRepositoryFake(), EnviadorEmailOsFake.comFalha());

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals("OS-0053", ordemServico.id());
        assertEquals(ordemServico, repositorio.salvas().get("OS-0053"));
    }

    @Test
    void deveManterOrdemServicoQuandoEnvioDeEmailEstaDesabilitado() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0054");
        ClienteRepositoryFake clientes = new ClienteRepositoryFake();
        EnviadorEmailOsFake enviador = EnviadorEmailOsFake.desabilitado();
        AgendamentoService service = new AgendamentoService(repositorio, clientes, enviador);

        OrdemServico ordemServico = service.agendar(dados(
                "Maria Silva", TELEFONE, EMAIL, "Fiat Uno 2015",
                TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertFalse(service.confirmacaoPorEmailHabilitada());
        assertTrue(enviador.enviadas().isEmpty());
        assertEquals(ordemServico, repositorio.salvas().get("OS-0054"));
    }

    private static DadosAgendamento dados(String nome, String telefone, String email, String veiculo,
                                          TipoServico tipoServico, LocalDateTime agendadoPara) {
        return new DadosAgendamento(
                nome, telefone, email, veiculo, "Troca de bateria",
                tipoServico, FormaPagamento.PIX,
                new BigDecimal("100.00"), new BigDecimal("110.00"), agendadoPara, false,
                ENDERECO);
    }

    private static OrdemServico ordemAtiva(String id, long clienteId, String veiculo,
                                           LocalDateTime agendadoPara) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico(id, clienteId, "Cliente " + clienteId, "11 99999-0000",
                veiculo, "Serviço", TipoServico.OFICINA, FormaPagamento.PIX, orcamento,
                agendadoPara, StatusOrdemServico.ABERTA);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
