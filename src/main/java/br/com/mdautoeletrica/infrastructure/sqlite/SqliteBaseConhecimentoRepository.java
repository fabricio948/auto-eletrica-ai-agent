package br.com.mdautoeletrica.infrastructure.sqlite;

import br.com.mdautoeletrica.application.BaseConhecimentoRepository;
import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Adaptador SQLite da porta {@link BaseConhecimentoRepository}, usando o
 * módulo FTS5 (Full-Text Search) para recuperação textual com ranking BM25.
 *
 * <p>A consulta do cliente nunca é repassada literalmente ao FTS5: ela é
 * reduzida a termos alfanuméricos (sem acentos) e remontada como uma expressão
 * segura de prefixos unidos por {@code OR}, evitando erros de sintaxe com
 * caracteres especiais como {@code "}, {@code *}, {@code -}, {@code ( )}.</p>
 */
@Repository
public class SqliteBaseConhecimentoRepository implements BaseConhecimentoRepository {

    private static final String DDL_TABELA = """
            CREATE TABLE IF NOT EXISTS base_conhecimento (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                titulo TEXT NOT NULL,
                categoria TEXT NOT NULL,
                conteudo TEXT NOT NULL
            )
            """;

    private static final String DDL_FTS = """
            CREATE VIRTUAL TABLE IF NOT EXISTS base_conhecimento_fts USING fts5(
                titulo, categoria, conteudo,
                tokenize = 'unicode61 remove_diacritics 2'
            )
            """;

    private static final String DDL_TRIGGER_INSERT = """
            CREATE TRIGGER IF NOT EXISTS base_conhecimento_ai
            AFTER INSERT ON base_conhecimento
            BEGIN
                INSERT INTO base_conhecimento_fts(rowid, titulo, categoria, conteudo)
                VALUES (new.id, new.titulo, new.categoria, new.conteudo);
            END
            """;

    private static final String DDL_TRIGGER_DELETE = """
            CREATE TRIGGER IF NOT EXISTS base_conhecimento_ad
            AFTER DELETE ON base_conhecimento
            BEGIN
                DELETE FROM base_conhecimento_fts WHERE rowid = old.id;
            END
            """;

    private static final String DDL_TRIGGER_UPDATE = """
            CREATE TRIGGER IF NOT EXISTS base_conhecimento_au
            AFTER UPDATE ON base_conhecimento
            BEGIN
                DELETE FROM base_conhecimento_fts WHERE rowid = old.id;
                INSERT INTO base_conhecimento_fts(rowid, titulo, categoria, conteudo)
                VALUES (new.id, new.titulo, new.categoria, new.conteudo);
            END
            """;

    /** Palavras que, em maiúsculas, são operadores do FTS5; nunca as repassamos. */
    private static final Set<String> OPERADORES_FTS = Set.of("or", "and", "not", "near");

    private static final Pattern TERMOS = Pattern.compile("[a-z0-9]+");

    private final JdbcClient jdbcClient;

    public SqliteBaseConhecimentoRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient não pode ser nulo");
        criarEstrutura();
    }

    private void criarEstrutura() {
        jdbcClient.sql(DDL_TABELA).update();
        jdbcClient.sql(DDL_FTS).update();
        jdbcClient.sql(DDL_TRIGGER_INSERT).update();
        jdbcClient.sql(DDL_TRIGGER_DELETE).update();
        jdbcClient.sql(DDL_TRIGGER_UPDATE).update();
    }

    @Override
    public void salvar(DocumentoConhecimento documento) {
        Objects.requireNonNull(documento, "documento não pode ser nulo");

        if (documento.id() == 0) {
            jdbcClient.sql("""
                            INSERT INTO base_conhecimento (titulo, categoria, conteudo)
                            VALUES (:titulo, :categoria, :conteudo)
                            """)
                    .param("titulo", documento.titulo())
                    .param("categoria", documento.categoria())
                    .param("conteudo", documento.conteudo())
                    .update();
            return;
        }

        jdbcClient.sql("""
                        INSERT INTO base_conhecimento (id, titulo, categoria, conteudo)
                        VALUES (:id, :titulo, :categoria, :conteudo)
                        ON CONFLICT(id) DO UPDATE SET
                            titulo = excluded.titulo,
                            categoria = excluded.categoria,
                            conteudo = excluded.conteudo
                        """)
                .param("id", documento.id())
                .param("titulo", documento.titulo())
                .param("categoria", documento.categoria())
                .param("conteudo", documento.conteudo())
                .update();
    }

    @Override
    public List<DocumentoConhecimento> buscarRelevantes(String consulta, int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("limite deve ser positivo: " + limite);
        }
        String expressao = expressaoFts(consulta);
        if (expressao.isEmpty()) {
            return List.of();
        }

        return jdbcClient.sql("""
                        SELECT rowid AS id, titulo, categoria, conteudo
                        FROM base_conhecimento_fts
                        WHERE base_conhecimento_fts MATCH :consulta
                        ORDER BY bm25(base_conhecimento_fts, 5.0, 2.0, 1.0)
                        LIMIT :limite
                        """)
                .param("consulta", expressao)
                .param("limite", limite)
                .query((rs, linha) -> new DocumentoConhecimento(
                        rs.getLong("id"),
                        rs.getString("titulo"),
                        rs.getString("categoria"),
                        rs.getString("conteudo")))
                .list();
    }

    @Override
    public long contarDocumentos() {
        Long total = jdbcClient.sql("SELECT COUNT(*) FROM base_conhecimento")
                .query(Long.class)
                .single();
        return total == null ? 0 : total;
    }

    /**
     * Converte a consulta livre do usuário em uma expressão FTS5 segura,
     * somente com termos alfanuméricos sem acento em modo prefixo ({@code termo*}).
     */
    static String expressaoFts(String consulta) {
        if (consulta == null || consulta.isBlank()) {
            return "";
        }
        String normalizada = Normalizer.normalize(consulta.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        Matcher matcher = TERMOS.matcher(normalizada);
        List<String> termos = new ArrayList<>();
        while (matcher.find()) {
            String termo = matcher.group();
            if (termo.length() >= 2 && !OPERADORES_FTS.contains(termo)) {
                termos.add(termo + "*");
            }
        }
        return String.join(" OR ", termos);
    }
}
