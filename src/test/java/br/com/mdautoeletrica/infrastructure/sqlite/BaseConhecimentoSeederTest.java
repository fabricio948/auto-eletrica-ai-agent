package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class BaseConhecimentoSeederTest {

    @TempDir
    Path diretorioTemporario;

    private DriverManagerDataSource dataSource;
    private SqliteBaseConhecimentoRepository repositorio;
    private BaseConhecimentoSeeder seeder;

    @BeforeEach
    void setUp() {
        dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("seed.db"));
        repositorio = new SqliteBaseConhecimentoRepository(JdbcClient.create(dataSource));
        seeder = new BaseConhecimentoSeeder(repositorio);
    }

    @Test
    void devePopularBaseVaziaComConhecimentoDaOficina() {
        int inseridos = seeder.popularSeVazio();

        assertEquals(BaseConhecimentoSeeder.DOCUMENTOS_INICIAIS.size(), inseridos);
        assertEquals(inseridos, repositorio.contarDocumentos());
        assertFalse(repositorio.buscarRelevantes("bateria", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("alternador", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("motor de partida", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("fusíveis", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("pix", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("cartão", 5).isEmpty());
        assertFalse(repositorio.buscarRelevantes("horário de funcionamento", 5).isEmpty());
        assertTrue(repositorio.buscarRelevantes("socorro", 5).stream()
                .map(DocumentoConhecimento::conteudo)
                .anyMatch(conteudo -> conteudo.contains("R$ 50,00")));
    }

    @Test
    void naoDeveDuplicarDocumentosAoExecutarNovamente() {
        seeder.popularSeVazio();
        long totalAposPrimeiraCarga = repositorio.contarDocumentos();

        int inseridosNaSegundaExecucao = seeder.popularSeVazio();

        assertEquals(0, inseridosNaSegundaExecucao);
        assertEquals(totalAposPrimeiraCarga, repositorio.contarDocumentos());
    }

    @Test
    void deveSerIdempotenteEntreReinicializacoesDaAplicacao() {
        seeder.popularSeVazio();
        long total = repositorio.contarDocumentos();

        SqliteBaseConhecimentoRepository reaberto = new SqliteBaseConhecimentoRepository(
                JdbcClient.create(dataSource));
        int inseridos = new BaseConhecimentoSeeder(reaberto).popularSeVazio();

        assertEquals(0, inseridos);
        assertEquals(total, reaberto.contarDocumentos());
    }

    @Test
    void deveRecusarRepositorioNulo() {
        assertThrows(NullPointerException.class, () -> new BaseConhecimentoSeeder(null));
    }
}
