package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.OrdemServico;
import java.util.List;
import java.util.Objects;

/**
 * Caso de uso de consulta das Ordens de Serviço registradas.
 */
public final class ConsultaOrdensServicoService {

    private final OrdemServicoRepository repositorio;

    public ConsultaOrdensServicoService(OrdemServicoRepository repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
    }

    public List<OrdemServico> listar() {
        return repositorio.listar();
    }
}
