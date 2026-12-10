package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.OrdemServico;
import java.util.Objects;
import java.util.Optional;

/**
 * Resultado de uma interação do atendimento: o texto exibido ao cliente e,
 * quando houver, a Ordem de Serviço criada deterministicamente.
 */
public record RespostaAtendimento(String texto, Optional<OrdemServico> ordemServico) {

    public RespostaAtendimento {
        texto = Objects.requireNonNull(texto, "texto não pode ser nulo");
        ordemServico = Objects.requireNonNull(ordemServico, "ordemServico não pode ser nula");
    }

    public static RespostaAtendimento apenasTexto(String texto) {
        return new RespostaAtendimento(texto, Optional.empty());
    }
}
