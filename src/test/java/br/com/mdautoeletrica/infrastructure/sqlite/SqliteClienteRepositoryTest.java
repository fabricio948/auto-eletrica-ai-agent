package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.Cliente;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class SqliteClienteRepositoryTest {

    @TempDir
    Path diretorioTemporario;

    private SqliteClienteRepository repositorio;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("clientes.db"));
        repositorio = new SqliteClienteRepository(JdbcClient.create(dataSource));
    }

    @Test
    void deveSalvarEBuscarClientePorTelefoneEEmail() {
        Cliente salvo = repositorio.salvar(Cliente.novo(
                "Maria Silva", "11 99999-0000", "Maria.Silva@Exemplo.com"));

        assertTrue(salvo.id() > 0);

        Cliente porTelefone = repositorio.buscarPorTelefone("11 99999-0000").orElseThrow();
        Cliente porEmail = repositorio.buscarPorEmail("MARIA.SILVA@EXEMPLO.COM").orElseThrow();

        assertEquals(salvo, porTelefone);
        assertEquals(salvo, porEmail);
        assertEquals("maria.silva@exemplo.com", porEmail.email());
    }

    @Test
    void deveRetornarVazioQuandoNaoEncontrar() {
        assertTrue(repositorio.buscarPorTelefone("11 90000-0000").isEmpty());
        assertTrue(repositorio.buscarPorEmail("ninguem@exemplo.com").isEmpty());
    }

    @Test
    void naoDevePermitirTelefoneDuplicado() {
        repositorio.salvar(Cliente.novo("Maria", "11 99999-0000", "maria@exemplo.com"));

        assertThrows(DataAccessException.class, () -> repositorio.salvar(
                Cliente.novo("Outra Pessoa", "11 99999-0000", "outra@exemplo.com")));
        assertEquals(1, repositorio.buscarPorTelefone("11 99999-0000").stream().count());
    }

    @Test
    void naoDevePermitirEmailDuplicado() {
        repositorio.salvar(Cliente.novo("Maria", "11 99999-0000", "maria@exemplo.com"));

        assertThrows(DataAccessException.class, () -> repositorio.salvar(
                Cliente.novo("Outra Pessoa", "11 98888-7777", "maria@exemplo.com")));
    }

    @Test
    void deveAtualizarClienteComIdExplicito() {
        Cliente salvo = repositorio.salvar(Cliente.novo(
                "Maria Silva", "11 99999-0000", "maria@exemplo.com"));

        repositorio.salvar(new Cliente(
                salvo.id(), "Maria Souza", "11 99999-0000", "maria@exemplo.com"));

        Cliente atualizado = repositorio.buscarPorTelefone("11 99999-0000").orElseThrow();
        assertEquals(salvo.id(), atualizado.id());
        assertEquals("Maria Souza", atualizado.nome());
    }
}
