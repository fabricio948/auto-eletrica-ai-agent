package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.OrdemServicoRepository;
import br.com.mdautoeletrica.domain.OrdemServico;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repositório em memória para testes de camadas superiores.
 */
public final class OrdemServicoRepositoryFake implements OrdemServicoRepository {

    private final Map<String, OrdemServico> salvas = new LinkedHashMap<>();
    private String proximoId;

    public OrdemServicoRepositoryFake(String proximoId) {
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
    public List<OrdemServico> listarAtivas() {
        return salvas.values().stream()
                .filter(ordemServico -> ordemServico.status().estaAtiva())
                .toList();
    }

    @Override
    public List<OrdemServico> listarAtivasPorCliente(long clienteId) {
        return salvas.values().stream()
                .filter(ordemServico -> ordemServico.status().estaAtiva())
                .filter(ordemServico -> ordemServico.clienteId() == clienteId)
                .toList();
    }

    @Override
    public String proximoId() {
        return proximoId;
    }

    public void definirProximoId(String proximoId) {
        this.proximoId = proximoId;
    }

    public Map<String, OrdemServico> salvas() {
        return salvas;
    }

    public boolean vazio() {
        return salvas.isEmpty();
    }
}
