package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.application.AgendamentoService;
import br.com.mdautoeletrica.application.DadosAgendamento;
import br.com.mdautoeletrica.domain.EnderecoAtendimento;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.testutil.ClienteRepositoryFake;
import br.com.mdautoeletrica.testutil.EnviadorEmailOsFake;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Integração do caso de uso de agendamento com o repositório SQLite real,
 * cobrindo a consulta de agenda antes da persistência da OS.
 */
class AgendamentoSqliteIntegrationTest {

    private static final LocalDateTime SEGUNDA_AS_DEZ = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final LocalDateTime SEGUNDA_AS_ONZE = LocalDateTime.of(2026, 12, 7, 11, 0);
    private static final LocalDateTime SEGUNDA_AS_QUATORZE = LocalDateTime.of(2026, 12, 7, 14, 0);

    @TempDir
    Path diretorioTemporario;

    private SqliteOrdemServicoRepository repositorio;
    private AgendamentoService service;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("agenda.db"));
        repositorio = new SqliteOrdemServicoRepository(JdbcClient.create(dataSource));
        service = new AgendamentoService(repositorio, new ClienteRepositoryFake(),
                EnviadorEmailOsFake.desabilitado());
    }

    @Test
    void deveConfirmarAgendamentoLivreDentroDoExpediente() {
        OrdemServico ordemServico = service.agendar(dados("Maria", "11 90000-0001",
                "maria@exemplo.com", "Fiat Uno", SEGUNDA_AS_DEZ));

        assertEquals("OS-0001", ordemServico.id());
        assertEquals(StatusOrdemServico.ABERTA, ordemServico.status());
        assertEquals(1, repositorio.listar().size());
        assertTrue(repositorio.buscarPorId("OS-0001").isPresent());
    }

    @Test
    void devePermitirQuartoCarroNoMesmoHorario() {
        for (int indice = 1; indice <= 3; indice++) {
            repositorio.salvar(ordemAtiva("OS-%04d".formatted(indice), 100 + indice,
                    "Veiculo " + indice, SEGUNDA_AS_DEZ));
        }

        OrdemServico ordemServico = service.agendar(dados("Maria", "11 90000-0001",
                "maria@exemplo.com", "Onix", SEGUNDA_AS_DEZ));

        assertEquals("OS-0004", ordemServico.id());
        assertEquals(4, repositorio.listar().size());
    }

    @Test
    void deveBloquearQuintoCarroNoMesmoHorarioSemPersistir() {
        for (int indice = 1; indice <= 4; indice++) {
            repositorio.salvar(ordemAtiva("OS-%04d".formatted(indice), 100 + indice,
                    "Veiculo " + indice, SEGUNDA_AS_DEZ));
        }

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Maria", "11 90000-0001",
                        "maria@exemplo.com", "Onix", SEGUNDA_AS_DEZ)));

        assertTrue(erro.getMessage().contains("capacidade máxima de 4 carros"));
        assertEquals(4, repositorio.listar().size());
    }

    @Test
    void deveBloquearHorarioAMenosDeTresHorasSemPersistir() {
        repositorio.salvar(ordemAtiva("OS-0001", 101, "Fiat Uno", SEGUNDA_AS_DEZ));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Maria", "11 90000-0001",
                        "maria@exemplo.com", "Onix", SEGUNDA_AS_ONZE)));

        assertTrue(erro.getMessage().contains("3 horas"));
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    void devePermitirHorarioExatamenteTresHorasDepois() {
        repositorio.salvar(ordemAtiva("OS-0001", 101, "Fiat Uno", SEGUNDA_AS_ONZE));

        service.agendar(dados("Maria", "11 90000-0001",
                "maria@exemplo.com", "Onix", SEGUNDA_AS_QUATORZE));

        assertEquals(2, repositorio.listar().size());
    }

    @Test
    void deveConfirmarSocorroComEnderecoCompleto() {
        EnderecoAtendimento endereco = new EnderecoAtendimento(
                "Rua das Flores", "123", "12345-678", "Perto da praça");
        DadosAgendamento dados = new DadosAgendamento(
                "Maria", "11 90000-0001", "maria@exemplo.com", "Fiat Uno",
                "Pane seca", TipoServico.SOCORRO, FormaPagamento.PIX,
                new BigDecimal("500.00"), new BigDecimal("520.00"),
                SEGUNDA_AS_DEZ, false, endereco);

        OrdemServico ordemServico = service.agendar(dados);

        assertEquals(endereco, ordemServico.enderecoAtendimento());
        assertEquals(endereco, repositorio.buscarPorId("OS-0001").orElseThrow()
                .enderecoAtendimento());
    }

    @Test
    void deveBloquearSocorroSemEnderecoSemPersistir() {
        DadosAgendamento dados = new DadosAgendamento(
                "Maria", "11 90000-0001", "maria@exemplo.com", "Fiat Uno",
                "Pane seca", TipoServico.SOCORRO, FormaPagamento.PIX,
                new BigDecimal("500.00"), new BigDecimal("520.00"), SEGUNDA_AS_DEZ);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados));

        assertTrue(erro.getMessage().contains("endereço"));
        assertTrue(repositorio.listar().isEmpty());
    }

    @Test
    void deveBloquearForaDoHorarioComercialSemPersistir() {
        LocalDateTime sabado = LocalDateTime.of(2026, 12, 12, 10, 0);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados("Maria", "11 90000-0001",
                        "maria@exemplo.com", "Onix", sabado)));

        assertTrue(erro.getMessage().contains("horário comercial"));
        assertTrue(repositorio.listar().isEmpty());
    }

    private static DadosAgendamento dados(String nome, String telefone, String email,
                                          String veiculo, LocalDateTime agendadoPara) {
        return new DadosAgendamento(nome, telefone, email, veiculo, "Troca de bateria",
                TipoServico.OFICINA, FormaPagamento.PIX, new BigDecimal("100.00"),
                new BigDecimal("110.00"), agendadoPara);
    }

    private static OrdemServico ordemAtiva(String id, long clienteId, String veiculo,
                                           LocalDateTime agendadoPara) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico(id, clienteId, "Cliente " + clienteId, "11 99999-0000",
                veiculo, "Serviço", TipoServico.OFICINA, FormaPagamento.PIX, orcamento,
                agendadoPara, StatusOrdemServico.ABERTA);
    }
}
