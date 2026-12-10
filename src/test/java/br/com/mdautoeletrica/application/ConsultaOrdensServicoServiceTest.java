package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.testutil.OrdemServicoRepositoryFake;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConsultaOrdensServicoServiceTest {

    @Test
    void deveListarOrdensDoRepositorio() {
        OrdemServicoRepositoryFake repositorio = new OrdemServicoRepositoryFake("OS-0003");
        repositorio.salvar(ordem("OS-0001"));
        repositorio.salvar(ordem("OS-0002"));

        List<OrdemServico> ordens = new ConsultaOrdensServicoService(repositorio).listar();

        assertEquals(List.of("OS-0001", "OS-0002"),
                ordens.stream().map(OrdemServico::id).toList());
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHouverOrdens() {
        ConsultaOrdensServicoService service =
                new ConsultaOrdensServicoService(new OrdemServicoRepositoryFake("OS-0001"));

        assertTrue(service.listar().isEmpty());
    }

    @Test
    void deveRecusarRepositorioNulo() {
        assertThrows(NullPointerException.class, () -> new ConsultaOrdensServicoService(null));
    }

    private static OrdemServico ordem(String id) {
        Orcamento orcamento = Orcamento.para(
                new BigDecimal("100.00"), new BigDecimal("110.00"), TipoServico.OFICINA);
        return new OrdemServico(id, 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
                "Troca de bateria", TipoServico.OFICINA, FormaPagamento.PIX, orcamento,
                LocalDateTime.of(2026, 12, 14, 10, 0), StatusOrdemServico.ABERTA);
    }
}
