package br.com.mdautoeletrica.infrastructure.sqlite;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class SqliteBaseConhecimentoRepositoryTest {

    @TempDir
    Path diretorioTemporario;

    private SqliteBaseConhecimentoRepository repositorio;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite:" + diretorioTemporario.resolve("conhecimento.db"));
        repositorio = new SqliteBaseConhecimentoRepository(JdbcClient.create(dataSource));
    }

    @Test
    void deveIniciarComBaseVazia() {
        assertEquals(0, repositorio.contarDocumentos());
    }

    @Test
    void deveSalvarEBuscarDocumentosRelevantes() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria: teste, carga e troca",
                "Serviços",
                "Testamos e trocamos baterias de carros e utilitários."));
        repositorio.salvar(DocumentoConhecimento.novo(
                "Formas de pagamento",
                "Pagamento",
                "Aceitamos Pix e Cartão em todos os serviços."));

        List<DocumentoConhecimento> encontrados = repositorio.buscarRelevantes("bateria", 5);

        assertEquals(1, encontrados.size());
        assertEquals("Bateria: teste, carga e troca", encontrados.getFirst().titulo());
        assertTrue(encontrados.getFirst().id() > 0);
        assertEquals(2, repositorio.contarDocumentos());
    }

    @Test
    void devePriorizarDocumentoMaisRelevante() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Formas de pagamento",
                "Pagamento",
                "Aceitamos Pix e Cartão; a bateria pode ter valor diferente."));
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria: teste, carga e troca",
                "Serviços",
                "Testamos e trocamos baterias de carros e utilitários."));

        List<DocumentoConhecimento> encontrados = repositorio.buscarRelevantes("bateria", 5);

        assertTrue(encontrados.size() >= 2);
        assertEquals("Bateria: teste, carga e troca", encontrados.getFirst().titulo());
    }

    @Test
    void deveSanitizarCaracteresEspeciaisDaConsulta() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Alternador e sistema de carga",
                "Serviços",
                "Diagnosticamos luz de bateria acesa e falhas de carga."));
        repositorio.salvar(DocumentoConhecimento.novo(
                "Chicote elétrico e fusíveis",
                "Serviços",
                "Reparo de chicote, curtos e fusíveis queimados."));

        String consulta = "\"alternador\" - (fusíveis) OR *; DROP TABLE base_conhecimento; --";

        List<DocumentoConhecimento> encontrados = assertDoesNotThrow(
                () -> repositorio.buscarRelevantes(consulta, 5));

        List<String> titulos = encontrados.stream()
                .map(DocumentoConhecimento::titulo)
                .toList();
        assertTrue(titulos.stream().anyMatch(titulo -> titulo.startsWith("Alternador")));
        assertTrue(titulos.stream().anyMatch(titulo -> titulo.startsWith("Chicote")));
    }

    @Test
    void deveRetornarVazioQuandoNaoHouverCorrespondencia() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria", "Serviços", "Troca de bateria."));

        assertTrue(repositorio.buscarRelevantes("helicóptero", 5).isEmpty());
    }

    @Test
    void deveRetornarVazioParaConsultaSemTermosValidos() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria", "Serviços", "Troca de bateria."));

        assertTrue(repositorio.buscarRelevantes("  *()\"-  ", 5).isEmpty());
    }

    @Test
    void deveRecusarLimiteNaoPositivo() {
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.buscarRelevantes("bateria", 0));
    }

    @Test
    void deveManterIndiceSincronizadoAoAtualizarDocumento() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria", "Serviços", "Troca de bateria."));
        DocumentoConhecimento salvo = repositorio.buscarRelevantes("bateria", 1).getFirst();

        repositorio.salvar(new DocumentoConhecimento(
                salvo.id(), "Alternador", "Serviços", "Reparo no alternador."));

        assertTrue(repositorio.buscarRelevantes("bateria", 5).isEmpty());
        assertEquals("Alternador",
                repositorio.buscarRelevantes("alternador", 1).getFirst().titulo());
        assertEquals(1, repositorio.contarDocumentos());
    }

    @Test
    void naoDeveRetornarMaisQueOLimitePedido() {
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria 1", "Serviços", "Troca de bateria."));
        repositorio.salvar(DocumentoConhecimento.novo(
                "Bateria 2", "Serviços", "Teste de bateria."));

        assertEquals(1, repositorio.buscarRelevantes("bateria", 1).size());
    }

    @Test
    void deveAceitarConsultaNulaOuEmBranco() {
        assertTrue(repositorio.buscarRelevantes(null, 5).isEmpty());
        assertTrue(repositorio.buscarRelevantes("   ", 5).isEmpty());
    }
}
