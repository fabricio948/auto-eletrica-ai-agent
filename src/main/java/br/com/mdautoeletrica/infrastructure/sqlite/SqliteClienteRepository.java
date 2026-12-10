package br.com.mdautoeletrica.infrastructure.sqlite;

import br.com.mdautoeletrica.application.ClienteRepository;
import br.com.mdautoeletrica.domain.Cliente;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Adaptador SQLite da porta {@link ClienteRepository}. A tabela {@code clientes}
 * é criada na inicialização, com unicidade de telefone e e-mail para permitir
 * o reaproveitamento do cadastro no agendamento.
 */
@Repository
public class SqliteClienteRepository implements ClienteRepository {

    private static final String DDL = """
            CREATE TABLE IF NOT EXISTS clientes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                telefone TEXT NOT NULL UNIQUE,
                email TEXT NOT NULL UNIQUE
            )
            """;

    private static final String CAMPOS = "id, nome, telefone, email";

    private final JdbcClient jdbcClient;

    public SqliteClienteRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient não pode ser nulo");
        jdbcClient.sql(DDL).update();
    }

    @Override
    public Cliente salvar(Cliente cliente) {
        Objects.requireNonNull(cliente, "cliente não pode ser nulo");

        if (cliente.id() == 0) {
            KeyHolder chave = new GeneratedKeyHolder();
            jdbcClient.sql("""
                            INSERT INTO clientes (nome, telefone, email)
                            VALUES (:nome, :telefone, :email)
                            """)
                    .param("nome", cliente.nome())
                    .param("telefone", cliente.telefone())
                    .param("email", cliente.email())
                    .update(chave);

            Number id = chave.getKey();
            if (id == null) {
                throw new IllegalStateException("não foi possível obter o id do cliente");
            }
            return new Cliente(id.longValue(), cliente.nome(), cliente.telefone(), cliente.email());
        }

        jdbcClient.sql("""
                        INSERT INTO clientes (id, nome, telefone, email)
                        VALUES (:id, :nome, :telefone, :email)
                        ON CONFLICT(id) DO UPDATE SET
                            nome = excluded.nome,
                            telefone = excluded.telefone,
                            email = excluded.email
                        """)
                .param("id", cliente.id())
                .param("nome", cliente.nome())
                .param("telefone", cliente.telefone())
                .param("email", cliente.email())
                .update();
        return cliente;
    }

    @Override
    public Optional<Cliente> buscarPorTelefone(String telefone) {
        Objects.requireNonNull(telefone, "telefone não pode ser nulo");
        return jdbcClient.sql("SELECT " + CAMPOS + " FROM clientes WHERE telefone = :telefone")
                .param("telefone", telefone.strip())
                .query(this::mapear)
                .optional();
    }

    @Override
    public Optional<Cliente> buscarPorEmail(String email) {
        Objects.requireNonNull(email, "email não pode ser nulo");
        return jdbcClient.sql("SELECT " + CAMPOS + " FROM clientes WHERE email = :email")
                .param("email", email.strip().toLowerCase(Locale.ROOT))
                .query(this::mapear)
                .optional();
    }

    private Cliente mapear(ResultSet rs, int linha) throws SQLException {
        return new Cliente(
                rs.getLong("id"),
                rs.getString("nome"),
                rs.getString("telefone"),
                rs.getString("email"));
    }
}
