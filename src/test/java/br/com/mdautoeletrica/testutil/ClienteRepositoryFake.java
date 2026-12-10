package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.ClienteRepository;
import br.com.mdautoeletrica.domain.Cliente;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Repositório de clientes em memória para testes das camadas superiores.
 */
public final class ClienteRepositoryFake implements ClienteRepository {

    private final Map<Long, Cliente> clientes = new LinkedHashMap<>();
    private long proximoId = 1;

    @Override
    public Cliente salvar(Cliente cliente) {
        Objects.requireNonNull(cliente, "cliente não pode ser nulo");
        long id = cliente.id() == 0 ? proximoId : cliente.id();
        Cliente salvo = new Cliente(
                id, cliente.nome(), cliente.telefone(), cliente.email());
        clientes.put(id, salvo);
        proximoId = Math.max(proximoId, id + 1);
        return salvo;
    }

    @Override
    public Optional<Cliente> buscarPorTelefone(String telefone) {
        if (telefone == null) {
            return Optional.empty();
        }
        return clientes.values().stream()
                .filter(cliente -> cliente.telefone().equals(telefone.strip()))
                .findFirst();
    }

    @Override
    public Optional<Cliente> buscarPorEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String normalizado = email.strip().toLowerCase(Locale.ROOT);
        return clientes.values().stream()
                .filter(cliente -> cliente.email().equals(normalizado))
                .findFirst();
    }

    public List<Cliente> clientes() {
        return List.copyOf(clientes.values());
    }
}
