package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.EnderecoAtendimento;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class SqliteOrdemServicoRepositoryTest {

    private static final LocalDateTime SEGUNDA_AS_NOVE_E_MEIA = LocalDateTime.of(2026, 12, 7, 9, 30);
    private static final LocalDateTime SEGUNDA_AS_QUATORZE = LocalDateTime.of(2026, 12, 7, 14, 0);
    private static final EnderecoAtendimento ENDERECO = new EnderecoAtendimento(
            "Rua das Flores", "123", "12345-678", "Perto da praça");

    @TempDir
    Path diretorioTemporario;

    private JdbcClient jdbcClient;
    private SqliteOrdemServicoRepository repositorio;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("teste.db"));
        jdbcClient = JdbcClient.create(dataSource);
        repositorio = new SqliteOrdemServicoRepository(jdbcClient);
    }

    @Test
    void deveSalvarEBuscarOrdemServicoCompleta() {
        OrdemServico original = novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA);

        repositorio.salvar(original);
        OrdemServico encontrada = repositorio.buscarPorId("OS-0001").orElseThrow();

        assertEquals(original.id(), encontrada.id());
        assertEquals(original.clienteId(), encontrada.clienteId());
        assertEquals(original.clienteNome(), encontrada.clienteNome());
        assertEquals(original.clienteContato(), encontrada.clienteContato());
        assertEquals(original.veiculo(), encontrada.veiculo());
        assertEquals(original.descricaoServico(), encontrada.descricaoServico());
        assertEquals(original.tipoServico(), encontrada.tipoServico());
        assertEquals(original.formaPagamento(), encontrada.formaPagamento());
        assertEquals(original.agendadoPara(), encontrada.agendadoPara());
        assertEquals(original.status(), encontrada.status());
        assertEquals(ENDERECO, encontrada.enderecoAtendimento());
        assertValor("100.00", encontrada.orcamento().valorPix());
        assertValor("110.00", encontrada.orcamento().valorCartao());
        assertValor("50.00", encontrada.orcamento().taxaSocorro());
    }

    @Test
    void devePersistirAcrescimoDeParafusoSuporte() {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("500.00"), new BigDecimal("520.00"),
                TipoServico.SOCORRO, true);
        OrdemServico original = new OrdemServico(
                "OS-0001", 7, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria", TipoServico.SOCORRO, FormaPagamento.PIX,
                orcamento, SEGUNDA_AS_NOVE_E_MEIA, StatusOrdemServico.ABERTA, ENDERECO);

        repositorio.salvar(original);
        OrdemServico encontrada = repositorio.buscarPorId("OS-0001").orElseThrow();

        assertTrue(encontrada.orcamento().acrescimoParafusoSuporte());
        assertValor("120.00", encontrada.orcamento().valorAcrescimoParafusoSuporte());
        assertValor("670.00", encontrada.orcamento().totalPix());
    }

    @Test
    void deveRetornarVazioAoBuscarIdInexistente() {
        assertTrue(repositorio.buscarPorId("OS-9999").isEmpty());
    }

    @Test
    void deveGerarProximoIdSequencial() {
        assertEquals("OS-0001", repositorio.proximoId());

        repositorio.salvar(novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));

        assertEquals("OS-0002", repositorio.proximoId());
    }

    @Test
    void deveListarOrdenadoPorId() {
        repositorio.salvar(novaOrdemServico(
                "OS-0002", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico(
                "OS-0001", 8, "Gol 2018", SEGUNDA_AS_QUATORZE,
                StatusOrdemServico.ABERTA));

        List<String> ids = repositorio.listar().stream().map(OrdemServico::id).toList();

        assertEquals(List.of("OS-0001", "OS-0002"), ids);
    }

    @Test
    void deveAtualizarOrdemServicoExistenteAoSalvar() {
        repositorio.salvar(novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.EM_ANDAMENTO));

        OrdemServico atualizada = repositorio.buscarPorId("OS-0001").orElseThrow();

        assertEquals(StatusOrdemServico.EM_ANDAMENTO, atualizada.status());
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    void deveListarSomenteOrdensAtivas() {
        repositorio.salvar(novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico(
                "OS-0002", 7, "Gol 2018", SEGUNDA_AS_QUATORZE,
                StatusOrdemServico.EM_ANDAMENTO));
        repositorio.salvar(novaOrdemServico(
                "OS-0003", 8, "Onix 2020", LocalDateTime.of(2026, 12, 8, 9, 30),
                StatusOrdemServico.CONCLUIDA));
        repositorio.salvar(novaOrdemServico(
                "OS-0004", 9, "Civic 2021", LocalDateTime.of(2026, 12, 8, 14, 0),
                StatusOrdemServico.CANCELADA));

        List<String> ativas = repositorio.listarAtivas().stream()
                .map(OrdemServico::id)
                .toList();

        assertEquals(List.of("OS-0001", "OS-0002"), ativas);
    }

    @Test
    void deveCriarIndiceParaConsultaDeAgenda() {
        Integer indices = jdbcClient.sql("""
                        SELECT COUNT(*) FROM sqlite_master
                        WHERE type = 'index' AND name = 'idx_ordens_servico_status_agendado'
                        """)
                .query(Integer.class)
                .single();

        assertEquals(1, indices);
    }

    @Test
    void deveListarOrdensAtivasPorCliente() {
        repositorio.salvar(novaOrdemServico(
                "OS-0001", 7, "Fiat Uno 2015", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico(
                "OS-0002", 7, "Gol 2018", SEGUNDA_AS_QUATORZE,
                StatusOrdemServico.EM_ANDAMENTO));
        repositorio.salvar(novaOrdemServico(
                "OS-0003", 8, "Onix 2020", SEGUNDA_AS_NOVE_E_MEIA,
                StatusOrdemServico.ABERTA));

        List<String> doCliente = repositorio.listarAtivasPorCliente(7).stream()
                .map(OrdemServico::id)
                .toList();

        assertEquals(List.of("OS-0001", "OS-0002"), doCliente);
        assertTrue(repositorio.listarAtivasPorCliente(99).isEmpty());
    }

    @Test
    void deveMigrarTabelaAntigaAdicionandoCamposDoCliente() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("legado.db"));
        JdbcClient legado = JdbcClient.create(dataSource);
        legado.sql("""
                        CREATE TABLE ordens_servico (
                            id TEXT PRIMARY KEY,
                            cliente_nome TEXT NOT NULL,
                            cliente_contato TEXT NOT NULL,
                            descricao_servico TEXT NOT NULL,
                            tipo_servico TEXT NOT NULL,
                            forma_pagamento TEXT NOT NULL,
                            valor_pix TEXT NOT NULL,
                            valor_cartao TEXT NOT NULL,
                            taxa_socorro TEXT NOT NULL,
                            agendado_para TEXT NOT NULL,
                            status TEXT NOT NULL
                        )
                        """)
                .update();
        legado.sql("""
                        INSERT INTO ordens_servico VALUES (
                            'OS-0001', 'Maria Silva', '11 99999-0000', 'Troca de bateria',
                            'OFICINA', 'PIX', '100.00', '110.00', '0.00',
                            '2026-12-07T09:30', 'ABERTA')
                        """)
                .update();

        SqliteOrdemServicoRepository migrado = new SqliteOrdemServicoRepository(legado);
        OrdemServico encontrada = migrado.buscarPorId("OS-0001").orElseThrow();

        assertEquals(0, encontrada.clienteId());
        assertEquals("não informado", encontrada.veiculo());
    }

    @Test
    void devePreencherEnderecoLegadoDeSocorroNaMigracao() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("legado-socorro.db"));
        JdbcClient legado = JdbcClient.create(dataSource);
        legado.sql("""
                        CREATE TABLE ordens_servico (
                            id TEXT PRIMARY KEY,
                            cliente_nome TEXT NOT NULL,
                            cliente_contato TEXT NOT NULL,
                            descricao_servico TEXT NOT NULL,
                            tipo_servico TEXT NOT NULL,
                            forma_pagamento TEXT NOT NULL,
                            valor_pix TEXT NOT NULL,
                            valor_cartao TEXT NOT NULL,
                            taxa_socorro TEXT NOT NULL,
                            agendado_para TEXT NOT NULL,
                            status TEXT NOT NULL
                        )
                        """)
                .update();
        legado.sql("""
                        INSERT INTO ordens_servico VALUES (
                            'OS-0001', 'Maria Silva', '11 99999-0000', 'Pane seca',
                            'SOCORRO', 'PIX', '100.00', '110.00', '50.00',
                            '2026-12-07T09:30', 'ABERTA')
                        """)
                .update();

        SqliteOrdemServicoRepository migrado = new SqliteOrdemServicoRepository(legado);
        EnderecoAtendimento endereco = migrado.buscarPorId("OS-0001").orElseThrow()
                .enderecoAtendimento();

        assertEquals("não informado", endereco.rua());
        assertEquals("s/n", endereco.numero());
        assertEquals("não informado", endereco.cep());
    }

    private static OrdemServico novaOrdemServico(String id, long clienteId, String veiculo,
                                                 LocalDateTime agendadoPara,
                                                 StatusOrdemServico status) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.SOCORRO);
        return new OrdemServico(id, clienteId, "Maria Silva", "11 99999-0000", veiculo,
                "Pane seca - " + veiculo, TipoServico.SOCORRO, FormaPagamento.CARTAO, orcamento,
                agendadoPara, status, ENDERECO);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
