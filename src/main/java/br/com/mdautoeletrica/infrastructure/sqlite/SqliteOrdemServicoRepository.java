package br.com.mdautoeletrica.infrastructure.sqlite;

import br.com.mdautoeletrica.application.OrdemServicoRepository;
import br.com.mdautoeletrica.domain.EnderecoAtendimento;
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
                cliente_id INTEGER NOT NULL,
                cliente_nome TEXT NOT NULL,
                cliente_contato TEXT NOT NULL,
                veiculo TEXT NOT NULL,
                descricao_servico TEXT NOT NULL,
                tipo_servico TEXT NOT NULL,
                forma_pagamento TEXT NOT NULL,
                valor_pix TEXT NOT NULL,
                valor_cartao TEXT NOT NULL,
                taxa_socorro TEXT NOT NULL,
                acrescimo_parafuso_suporte INTEGER NOT NULL DEFAULT 0,
                endereco_rua TEXT,
                endereco_numero TEXT,
                endereco_cep TEXT,
                endereco_ponto_referencia TEXT,
                agendado_para TEXT NOT NULL,
                status TEXT NOT NULL
            )
            """;

    private static final String CAMPOS = """
            id, cliente_id, cliente_nome, cliente_contato, veiculo, descricao_servico,
            tipo_servico, forma_pagamento, valor_pix, valor_cartao, taxa_socorro,
            acrescimo_parafuso_suporte, endereco_rua, endereco_numero, endereco_cep,
            endereco_ponto_referencia, agendado_para, status
            """;

    private static final String FILTRO_ATIVAS = "status IN ('ABERTA', 'EM_ANDAMENTO')";

    /** Acelera a consulta de agenda por status e horário. */
    private static final String INDICE_AGENDA = """
            CREATE INDEX IF NOT EXISTS idx_ordens_servico_status_agendado
            ON ordens_servico (status, agendado_para)
            """;

    private final JdbcClient jdbcClient;

    public SqliteOrdemServicoRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient não pode ser nulo");
        criarTabela();
        migrarColunasLegadas();
        criarIndiceAgenda();
    }

    private void criarTabela() {
        jdbcClient.sql(DDL).update();
    }

    /**
     * Bancos criados antes do cadastro de cliente ganham as novas colunas com
     * valores padrão, preservando os dados já existentes.
     */
    private void migrarColunasLegadas() {
        List<String> colunas = jdbcClient.sql("PRAGMA table_info(ordens_servico)")
                .query((rs, linha) -> rs.getString("name"))
                .list();
        if (!colunas.contains("cliente_id")) {
            jdbcClient.sql("""
                            ALTER TABLE ordens_servico
                            ADD COLUMN cliente_id INTEGER NOT NULL DEFAULT 0
                            """)
                    .update();
        }
        if (!colunas.contains("veiculo")) {
            jdbcClient.sql("""
                            ALTER TABLE ordens_servico
                            ADD COLUMN veiculo TEXT NOT NULL DEFAULT 'não informado'
                            """)
                    .update();
        }
        if (!colunas.contains("acrescimo_parafuso_suporte")) {
            jdbcClient.sql("""
                            ALTER TABLE ordens_servico
                            ADD COLUMN acrescimo_parafuso_suporte INTEGER NOT NULL DEFAULT 0
                            """)
                    .update();
        }
        adicionarColunaEndereco(colunas, "endereco_rua");
        adicionarColunaEndereco(colunas, "endereco_numero");
        adicionarColunaEndereco(colunas, "endereco_cep");
        adicionarColunaEndereco(colunas, "endereco_ponto_referencia");
        preencherEnderecoLegadoDeSocorro();
    }

    private void adicionarColunaEndereco(List<String> colunas, String coluna) {
        if (!colunas.contains(coluna)) {
            jdbcClient.sql("ALTER TABLE ordens_servico ADD COLUMN " + coluna + " TEXT").update();
        }
    }

    /**
     * Bancos anteriores a este passo não tinham endereço. Para que as OS de
     * socorro já gravadas continuem legíveis, preenche um marcador legível.
     */
    private void preencherEnderecoLegadoDeSocorro() {
        jdbcClient.sql("""
                        UPDATE ordens_servico
                        SET endereco_rua = 'não informado',
                            endereco_numero = 's/n',
                            endereco_cep = 'não informado'
                        WHERE tipo_servico = 'SOCORRO' AND endereco_rua IS NULL
                        """)
                .update();
    }

    private void criarIndiceAgenda() {
        jdbcClient.sql(INDICE_AGENDA).update();
    }

    @Override
    public void salvar(OrdemServico ordemServico) {
        Objects.requireNonNull(ordemServico, "ordemServico não pode ser nula");

        EnderecoAtendimento endereco = ordemServico.enderecoAtendimento();
        jdbcClient.sql("""
                        INSERT INTO ordens_servico (
                            id, cliente_id, cliente_nome, cliente_contato, veiculo,
                            descricao_servico, tipo_servico, forma_pagamento, valor_pix,
                            valor_cartao, taxa_socorro, acrescimo_parafuso_suporte,
                            endereco_rua, endereco_numero, endereco_cep,
                            endereco_ponto_referencia, agendado_para, status)
                        VALUES (
                            :id, :clienteId, :clienteNome, :clienteContato, :veiculo,
                            :descricaoServico, :tipoServico, :formaPagamento, :valorPix,
                            :valorCartao, :taxaSocorro, :acrescimoParafusoSuporte,
                            :enderecoRua, :enderecoNumero, :enderecoCep,
                            :enderecoPontoReferencia, :agendadoPara, :status)
                        ON CONFLICT(id) DO UPDATE SET
                            cliente_id = excluded.cliente_id,
                            cliente_nome = excluded.cliente_nome,
                            cliente_contato = excluded.cliente_contato,
                            veiculo = excluded.veiculo,
                            descricao_servico = excluded.descricao_servico,
                            tipo_servico = excluded.tipo_servico,
                            forma_pagamento = excluded.forma_pagamento,
                            valor_pix = excluded.valor_pix,
                            valor_cartao = excluded.valor_cartao,
                            taxa_socorro = excluded.taxa_socorro,
                            acrescimo_parafuso_suporte = excluded.acrescimo_parafuso_suporte,
                            endereco_rua = excluded.endereco_rua,
                            endereco_numero = excluded.endereco_numero,
                            endereco_cep = excluded.endereco_cep,
                            endereco_ponto_referencia = excluded.endereco_ponto_referencia,
                            agendado_para = excluded.agendado_para,
                            status = excluded.status
                        """)
                .param("id", ordemServico.id())
                .param("clienteId", ordemServico.clienteId())
                .param("clienteNome", ordemServico.clienteNome())
                .param("clienteContato", ordemServico.clienteContato())
                .param("veiculo", ordemServico.veiculo())
                .param("descricaoServico", ordemServico.descricaoServico())
                .param("tipoServico", ordemServico.tipoServico().name())
                .param("formaPagamento", ordemServico.formaPagamento().name())
                .param("valorPix", ordemServico.orcamento().valorPix().toPlainString())
                .param("valorCartao", ordemServico.orcamento().valorCartao().toPlainString())
                .param("taxaSocorro", ordemServico.orcamento().taxaSocorro().toPlainString())
                .param("acrescimoParafusoSuporte",
                        ordemServico.orcamento().acrescimoParafusoSuporte() ? 1 : 0)
                .param("enderecoRua", endereco == null ? null : endereco.rua())
                .param("enderecoNumero", endereco == null ? null : endereco.numero())
                .param("enderecoCep", endereco == null ? null : endereco.cep())
                .param("enderecoPontoReferencia",
                        endereco == null ? null : endereco.pontoReferencia())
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
    public List<OrdemServico> listarAtivas() {
        return jdbcClient.sql("SELECT " + CAMPOS + " FROM ordens_servico WHERE "
                        + FILTRO_ATIVAS + " ORDER BY agendado_para, id")
                .query(this::mapear)
                .list();
    }

    @Override
    public List<OrdemServico> listarAtivasPorCliente(long clienteId) {
        return jdbcClient.sql("SELECT " + CAMPOS + " FROM ordens_servico WHERE "
                        + FILTRO_ATIVAS + " AND cliente_id = :clienteId ORDER BY agendado_para, id")
                .param("clienteId", clienteId)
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
                new BigDecimal(rs.getString("taxa_socorro")),
                rs.getInt("acrescimo_parafuso_suporte") != 0);

        return new OrdemServico(
                rs.getString("id"),
                rs.getLong("cliente_id"),
                rs.getString("cliente_nome"),
                rs.getString("cliente_contato"),
                rs.getString("veiculo"),
                rs.getString("descricao_servico"),
                TipoServico.valueOf(rs.getString("tipo_servico")),
                FormaPagamento.valueOf(rs.getString("forma_pagamento")),
                orcamento,
                LocalDateTime.parse(rs.getString("agendado_para")),
                StatusOrdemServico.valueOf(rs.getString("status")),
                mapearEndereco(rs));
    }

    private EnderecoAtendimento mapearEndereco(ResultSet rs) throws SQLException {
        String rua = rs.getString("endereco_rua");
        if (rua == null || rua.isBlank()) {
            return null;
        }
        return new EnderecoAtendimento(
                rua,
                rs.getString("endereco_numero"),
                rs.getString("endereco_cep"),
                rs.getString("endereco_ponto_referencia"));
    }
}
