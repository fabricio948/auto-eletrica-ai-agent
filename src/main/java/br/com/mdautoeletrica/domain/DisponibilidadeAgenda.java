package br.com.mdautoeletrica.domain;

import java.util.Optional;

/**
 * Resultado explícito da verificação de disponibilidade de um horário na
 * agenda da oficina. Quando indisponível, carrega o motivo legível para que a
 * camada de atendimento possa explicar a recusa ao cliente.
 */
public final class DisponibilidadeAgenda {

    private static final DisponibilidadeAgenda DISPONIVEL = new DisponibilidadeAgenda(null);

    private final String motivo;

    private DisponibilidadeAgenda(String motivo) {
        this.motivo = motivo;
    }

    /** Resultado para um horário livre, dentro do expediente e da capacidade. */
    public static DisponibilidadeAgenda disponivel() {
        return DISPONIVEL;
    }

    /** Resultado para um horário recusado, com o motivo da indisponibilidade. */
    public static DisponibilidadeAgenda indisponivel(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("motivo da indisponibilidade não pode ser vazio");
        }
        return new DisponibilidadeAgenda(motivo.strip());
    }

    public boolean estaDisponivel() {
        return motivo == null;
    }

    public boolean estaIndisponivel() {
        return !estaDisponivel();
    }

    /** Motivo da indisponibilidade; vazio quando o horário está disponível. */
    public Optional<String> motivo() {
        return Optional.ofNullable(motivo);
    }
}
