package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.OrdemServico;
import java.util.List;
import java.util.Optional;

/**
 * Porta de persistência de Ordens de Serviço, independente de banco ou framework.
 */
public interface OrdemServicoRepository {

    void salvar(OrdemServico ordemServico);

    Optional<OrdemServico> buscarPorId(String id);

    List<OrdemServico> listar();

    /** Gera o próximo código sequencial de OS (ex.: {@code OS-0001}). */
    String proximoId();
}
