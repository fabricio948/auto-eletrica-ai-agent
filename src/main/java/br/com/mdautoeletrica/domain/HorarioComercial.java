package br.com.mdautoeletrica.domain;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Regra determinística de horário de funcionamento da MD Auto Elétrica:
 * segunda a sexta, das 08:00 às 12:00 e das 13:30 às 18:00.
 * Os intervalos são semiabertos: o horário de fechamento já conta como fechado.
 */
public final class HorarioComercial {

    public static final LocalTime ABERTURA_MANHA = LocalTime.of(8, 0);
    public static final LocalTime FECHAMENTO_MANHA = LocalTime.of(12, 0);
    public static final LocalTime ABERTURA_TARDE = LocalTime.of(13, 30);
    public static final LocalTime FECHAMENTO_TARDE = LocalTime.of(18, 0);

    private HorarioComercial() {
    }

    /**
     * Verifica se o atendimento está dentro do horário comercial no momento informado.
     *
     * @param momento data e hora a verificar
     * @return {@code true} se estiver aberto; {@code false} caso contrário
     */
    public static boolean estaAberto(LocalDateTime momento) {
        Objects.requireNonNull(momento, "momento não pode ser nulo");
        return estaAberto(momento.getDayOfWeek(), momento.toLocalTime());
    }

    /**
     * Verifica se o atendimento está dentro do horário comercial no dia e hora informados.
     *
     * @param dia  dia da semana
     * @param hora hora do dia
     * @return {@code true} se estiver aberto; {@code false} caso contrário
     */
    public static boolean estaAberto(DayOfWeek dia, LocalTime hora) {
        Objects.requireNonNull(dia, "dia não pode ser nulo");
        Objects.requireNonNull(hora, "hora não pode ser nula");
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            return false;
        }
        boolean manha = !hora.isBefore(ABERTURA_MANHA) && hora.isBefore(FECHAMENTO_MANHA);
        boolean tarde = !hora.isBefore(ABERTURA_TARDE) && hora.isBefore(FECHAMENTO_TARDE);
        return manha || tarde;
    }
}
