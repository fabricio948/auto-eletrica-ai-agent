package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @TempDir
    Path diretorioTemporario;

    private SqliteOrdemServicoRepository repositorio;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("teste.db"));
        repositorio = new SqliteOrdemServicoRepository(JdbcClient.create(dataSource));
    }

    @Test
    void deveSalvarEBuscarOrdemServicoCompleta() {
        OrdemServico original = novaOrdemServico("OS-0001", StatusOrdemServico.ABERTA);

        repositorio.salvar(original);
        OrdemServico encontrada = repositorio.buscarPorId("OS-0001").orElseThrow();

        assertEquals(original.id(), encontrada.id());
        assertEquals(original.clienteNome(), encontrada.clienteNome());
        assertEquals(original.clienteContato(), encontrada.clienteContato());
        assertEquals(original.descricaoServico(), encontrada.descricaoServico());
        assertEquals(original.tipoServico(), encontrada.tipoServico());
        assertEquals(original.formaPagamento(), encontrada.formaPagamento());
        assertEquals(original.agendadoPara(), encontrada.agendadoPara());
        assertEquals(original.status(), encontrada.status());
        assertValor("100.00", encontrada.orcamento().valorPix());
        assertValor("110.00", encontrada.orcamento().valorCartao());
        assertValor("50.00", encontrada.orcamento().taxaSocorro());
    }

    @Test
    void deveRetornarVazioAoBuscarIdInexistente() {
        assertTrue(repositorio.buscarPorId("OS-9999").isEmpty());
    }

    @Test
    void deveGerarProximoIdSequencial() {
        assertEquals("OS-0001", repositorio.proximoId());

        repositorio.salvar(novaOrdemServico("OS-0001", StatusOrdemServico.ABERTA));

        assertEquals("OS-0002", repositorio.proximoId());
    }

    @Test
    void deveListarOrdenadoPorId() {
        repositorio.salvar(novaOrdemServico("OS-0002", StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico("OS-0001", StatusOrdemServico.ABERTA));

        List<String> ids = repositorio.listar().stream().map(OrdemServico::id).toList();

        assertEquals(List.of("OS-0001", "OS-0002"), ids);
    }

    @Test
    void deveAtualizarOrdemServicoExistenteAoSalvar() {
        repositorio.salvar(novaOrdemServico("OS-0001", StatusOrdemServico.ABERTA));
        repositorio.salvar(novaOrdemServico("OS-0001", StatusOrdemServico.EM_ANDAMENTO));

        OrdemServico atualizada = repositorio.buscarPorId("OS-0001").orElseThrow();

        assertEquals(StatusOrdemServico.EM_ANDAMENTO, atualizada.status());
        assertEquals(1, repositorio.listar().size());
    }

    private static OrdemServico novaOrdemServico(String id, StatusOrdemServico status) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.SOCORRO);
        return new OrdemServico(id, "Maria Silva", "11 99999-0000", "Pane seca - Fiat Uno",
                TipoServico.SOCORRO, FormaPagamento.CARTAO, orcamento,
                SEGUNDA_AS_NOVE_E_MEIA, status);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
