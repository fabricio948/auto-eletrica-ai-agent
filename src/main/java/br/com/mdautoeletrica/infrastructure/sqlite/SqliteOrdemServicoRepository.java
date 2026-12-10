package br.com.mdautoeletrica.infrastructure.sqlite;

import br.com.mdautoeletrica.application.OrdemServicoRepository;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Adaptador SQLite da porta {@link OrdemServicoRepository}, usando
 * {@link JdbcClient}. A tabela é criada automaticamente na inicialização do bean.
 * Valores monetários são persistidos como texto para preservar a precisão do
 * {@link BigDecimal}.
 */
@Repository
public class SqliteOrdemServicoRepository implements OrdemServicoRepository {

    private static final String DDL = """
            CREATE TABLE IF NOT EXISTS ordens_servico (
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
            """;

    private static final String CAMPOS = """
            id, cliente_nome, cliente_contato, descricao_servico, tipo_servico,
            forma_pagamento, valor_pix, valor_cartao, taxa_socorro, agendado_para, status
            """;

    private final JdbcClient jdbcClient;

    public SqliteOrdemServicoRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient não pode ser nulo");
        criarTabela();
    }

    private void criarTabela() {
        jdbcClient.sql(DDL).update();
    }

    @Override
    public void salvar(OrdemServico ordemServico) {
        Objects.requireNonNull(ordemServico, "ordemServico não pode ser nula");

        jdbcClient.sql("""
                        INSERT INTO ordens_servico (
                            id, cliente_nome, cliente_contato, descricao_servico, tipo_servico,
                            forma_pagamento, valor_pix, valor_cartao, taxa_socorro, agendado_para, status)
                        VALUES (
                            :id, :clienteNome, :clienteContato, :descricaoServico, :tipoServico,
                            :formaPagamento, :valorPix, :valorCartao, :taxaSocorro, :agendadoPara, :status)
                        ON CONFLICT(id) DO UPDATE SET
                            cliente_nome = excluded.cliente_nome,
                            cliente_contato = excluded.cliente_contato,
                            descricao_servico = excluded.descricao_servico,
                            tipo_servico = excluded.tipo_servico,
                            forma_pagamento = excluded.forma_pagamento,
                            valor_pix = excluded.valor_pix,
                            valor_cartao = excluded.valor_cartao,
                            taxa_socorro = excluded.taxa_socorro,
                            agendado_para = excluded.agendado_para,
                            status = excluded.status
                        """)
                .param("id", ordemServico.id())
                .param("clienteNome", ordemServico.clienteNome())
                .param("clienteContato", ordemServico.clienteContato())
                .param("descricaoServico", ordemServico.descricaoServico())
                .param("tipoServico", ordemServico.tipoServico().name())
                .param("formaPagamento", ordemServico.formaPagamento().name())
                .param("valorPix", ordemServico.orcamento().valorPix().toPlainString())
                .param("valorCartao", ordemServico.orcamento().valorCartao().toPlainString())
                .param("taxaSocorro", ordemServico.orcamento().taxaSocorro().toPlainString())
                .param("agendadoPara", ordemServico.agendadoPara().toString())
                .param("status", ordemServico.status().name())
                .update();
    }

    @Override
    public Optional<OrdemServico> buscarPorId(String id) {
        Objects.requireNonNull(id, "id não pode ser nulo");

        return jdbcClient.sql("SELECT " + CAMPOS + " FROM ordens_servico WHERE id = :id")
                .param("id", id)
                .query(this::mapear)
                .optional();
    }

    @Override
    public List<OrdemServico> listar() {
        return jdbcClient.sql("SELECT " + CAMPOS + " FROM ordens_servico ORDER BY id")
                .query(this::mapear)
                .list();
    }

    @Override
    public String proximoId() {
        Integer proximo = jdbcClient.sql("""
                        SELECT COALESCE(MAX(CAST(SUBSTR(id, 4) AS INTEGER)), 0) + 1
                        FROM ordens_servico
                        WHERE id LIKE 'OS-%'
                        """)
                .query(Integer.class)
                .single();
        return "OS-%04d".formatted(proximo);
    }

    private OrdemServico mapear(ResultSet rs, int linha) throws SQLException {
        Orcamento orcamento = new Orcamento(
                new BigDecimal(rs.getString("valor_pix")),
                new BigDecimal(rs.getString("valor_cartao")),
                new BigDecimal(rs.getString("taxa_socorro")));

        return new OrdemServico(
                rs.getString("id"),
                rs.getString("cliente_nome"),
                rs.getString("cliente_contato"),
                rs.getString("descricao_servico"),
                TipoServico.valueOf(rs.getString("tipo_servico")),
                FormaPagamento.valueOf(rs.getString("forma_pagamento")),
                orcamento,
                LocalDateTime.parse(rs.getString("agendado_para")),
                StatusOrdemServico.valueOf(rs.getString("status")));
    }
}
