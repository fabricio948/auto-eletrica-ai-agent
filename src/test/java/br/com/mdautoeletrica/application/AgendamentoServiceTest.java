package br.com.mdautoeletrica.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AgendamentoServiceTest {

    private static final LocalDateTime SEGUNDA_AS_DEZ = LocalDateTime.of(2026, 12, 7, 10, 0);

    @Test
    void deveAgendarOrdemServicoDeOficinaSemTaxaDeSocorro() {
        RepositorioFake repositorio = new RepositorioFake("OS-0042");
        AgendamentoService service = new AgendamentoService(repositorio);

        OrdemServico ordemServico = service.agendar(dados(TipoServico.OFICINA, SEGUNDA_AS_DEZ));

        assertEquals("OS-0042", ordemServico.id());
        assertEquals(StatusOrdemServico.ABERTA, ordemServico.status());
        assertEquals(TipoServico.OFICINA, ordemServico.tipoServico());
        assertValor("0.00", ordemServico.orcamento().taxaSocorro());
        assertValor("100.00", ordemServico.orcamento().totalPix());
        assertValor("110.00", ordemServico.orcamento().totalCartao());
        assertEquals(ordemServico, repositorio.salvas.get("OS-0042"));
    }

    @Test
    void deveAgendarSocorroComTaxaFixaDeCinquenta() {
        RepositorioFake repositorio = new RepositorioFake("OS-0043");
        AgendamentoService service = new AgendamentoService(repositorio);

        OrdemServico ordemServico = service.agendar(dados(TipoServico.SOCORRO, SEGUNDA_AS_DEZ));

        assertValor("50.00", ordemServico.orcamento().taxaSocorro());
        assertValor("150.00", ordemServico.orcamento().totalPix());
        assertValor("160.00", ordemServico.orcamento().totalCartao());
        assertEquals(ordemServico, repositorio.salvas.get("OS-0043"));
    }

    @Test
    void deveRecusarAgendamentoForaDoHorarioComercialSemPersistir() {
        RepositorioFake repositorio = new RepositorioFake("OS-0044");
        AgendamentoService service = new AgendamentoService(repositorio);
        LocalDateTime sabado = LocalDateTime.of(2026, 12, 12, 10, 0);

        assertThrows(IllegalArgumentException.class,
                () -> service.agendar(dados(TipoServico.OFICINA, sabado)));
        assertTrue(repositorio.salvas.isEmpty());
    }

    @Test
    void deveRecusarDadosOuDependenciaNulos() {
        AgendamentoService service = new AgendamentoService(new RepositorioFake("OS-0001"));

        assertThrows(NullPointerException.class, () -> service.agendar(null));
        assertThrows(NullPointerException.class, () -> new AgendamentoService(null));
    }

    private static DadosAgendamento dados(TipoServico tipoServico, LocalDateTime agendadoPara) {
        return new DadosAgendamento(
                "Maria Silva", "11 99999-0000", "Troca de bateria - Fiat Uno",
                tipoServico, FormaPagamento.PIX,
                new BigDecimal("100.00"), new BigDecimal("110.00"), agendadoPara);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }

    private static final class RepositorioFake implements OrdemServicoRepository {

        private final String proximoId;
        private final Map<String, OrdemServico> salvas = new LinkedHashMap<>();

        private RepositorioFake(String proximoId) {
            this.proximoId = proximoId;
        }

        @Override
        public void salvar(OrdemServico ordemServico) {
            salvas.put(ordemServico.id(), ordemServico);
        }

        @Override
        public Optional<OrdemServico> buscarPorId(String id) {
            return Optional.ofNullable(salvas.get(id));
        }

        @Override
        public List<OrdemServico> listar() {
            return List.copyOf(salvas.values());
        }

        @Override
        public String proximoId() {
            return proximoId;
        }
    }
}
