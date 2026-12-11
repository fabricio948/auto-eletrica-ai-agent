package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.TipoServico;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ExtratorIntencaoAberturaOsTest {

    private static final String JSON = """
            {"clienteNome":"Fabricio","clienteTelefone":"51982171247","clienteEmail":"fabricio@exemplo.com","veiculo":"Argo 2023 1.0","descricaoServico":"Conserto de chicote elétrico","tipoServico":"OFICINA","formaPagamento":"PIX","valorPix":0.00,"valorCartao":0.00,"agendadoPara":"2026-12-11T15:45"}""";

    private final ExtratorIntencaoAberturaOs extrator = new ExtratorIntencaoAberturaOs();

    @Test
    void deveExtrairBlocoComFechamentoPadrao() {
        String resposta = "Segue o agendamento.\n[ABRIR_OS]\n" + JSON + "\n[/ABRIR_OS]";

        Optional<DadosAgendamento> dados = extrator.extrair(resposta);

        assertTrue(dados.isPresent());
        assertEquals("Fabricio", dados.get().clienteNome());
        assertEquals("Segue o agendamento.", extrator.removerBloco(resposta));
    }

    @Test
    void deveAceitarAspaExtraNoFechamentoDoBloco() {
        String resposta = "Segue o agendamento.\n[ABRIR_OS]\n" + JSON + "\n[/ABRIR_OS\"]";

        Optional<DadosAgendamento> dados = extrator.extrair(resposta);

        assertTrue(dados.isPresent());
        assertEquals("Argo 2023 1.0", dados.get().veiculo());
        assertEquals(TipoServico.OFICINA, dados.get().tipoServico());
        assertEquals(FormaPagamento.PIX, dados.get().formaPagamento());
        assertEquals(LocalDateTime.of(2026, 12, 11, 15, 45), dados.get().agendadoPara());
        assertEquals("Segue o agendamento.", extrator.removerBloco(resposta));
    }

    @Test
    void deveAssumirAcrescimoFalsoQuandoCampoAusente() {
        String resposta = "[ABRIR_OS]\n" + JSON + "\n[/ABRIR_OS]";

        Optional<DadosAgendamento> dados = extrator.extrair(resposta);

        assertTrue(dados.isPresent());
        assertFalse(dados.get().acrescimoParafusoSuporte());
    }

    @Test
    void deveExtrairAcrescimoDeParafusoSuporte() {
        String json = JSON.replace("\"agendadoPara\"",
                "\"acrescimoParafusoSuporte\":true,\"agendadoPara\"");
        String resposta = "[ABRIR_OS]\n" + json + "\n[/ABRIR_OS]";

        Optional<DadosAgendamento> dados = extrator.extrair(resposta);

        assertTrue(dados.orElseThrow().acrescimoParafusoSuporte());
    }

    @Test
    void deveRecusarAcrescimoComTipoInvalido() {
        String json = JSON.replace("\"agendadoPara\"",
                "\"acrescimoParafusoSuporte\":\"sim\",\"agendadoPara\"");
        String resposta = "[ABRIR_OS]\n" + json + "\n[/ABRIR_OS]";

        assertThrows(IllegalArgumentException.class, () -> extrator.extrair(resposta));
    }
}
