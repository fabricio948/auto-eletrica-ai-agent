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

    /** Lista as OS com status ativo ({@code ABERTA} ou {@code EM_ANDAMENTO}). */
    List<OrdemServico> listarAtivas();

    /** Lista as OS ativas de um cliente, independentemente do veículo. */
    List<OrdemServico> listarAtivasPorCliente(long clienteId);

    /** Gera o próximo código sequencial de OS (ex.: {@code OS-0001}). */
    String proximoId();
}
