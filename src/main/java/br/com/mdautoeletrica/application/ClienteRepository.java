package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.Cliente;
import java.util.Optional;

/**
 * Porta de cadastro leve de clientes (nome, telefone e e-mail), independente
 * de banco ou framework. A implementação concreta fica em {@code infrastructure}.
 */
public interface ClienteRepository {

    /**
     * Persiste um cliente.
     *
     * @param cliente cliente a salvar; quando {@code id} é {@code 0}, a
     *                implementação gera o identificador
     * @return o cliente persistido, com o identificador definitivo
     */
    Cliente salvar(Cliente cliente);

    Optional<Cliente> buscarPorTelefone(String telefone);

    Optional<Cliente> buscarPorEmail(String email);
}
