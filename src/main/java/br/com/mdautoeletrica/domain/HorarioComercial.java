package br.com.mdautoeletrica.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Regra determinística de horário de funcionamento da MD Auto Elétrica:
 * segunda a sexta, das 08:00 às 12:00 e das 13:30 às 18:00.
 * Os intervalos são semiabertos: o horário de fechamento já conta como fechado.
 * O intervalo de almoço (12:00 às 13:30), a noite (a partir das 18:00) e os
 * fins de semana ficam fechados.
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
        if (!ehDiaUtil(dia)) {
            return false;
        }
        boolean manha = !hora.isBefore(ABERTURA_MANHA) && hora.isBefore(FECHAMENTO_MANHA);
        boolean tarde = !hora.isBefore(ABERTURA_TARDE) && hora.isBefore(FECHAMENTO_TARDE);
        return manha || tarde;
    }

    /**
     * Calcula o próximo momento de abertura a partir do instante informado,
     * considerando almoço, noite e fim de semana.
     *
     * @param momento data e hora de referência
     * @return o próximo horário de abertura; vazio se a loja já está aberta
     */
    public static Optional<LocalDateTime> proximaAbertura(LocalDateTime momento) {
        Objects.requireNonNull(momento, "momento não pode ser nulo");
        if (estaAberto(momento)) {
            return Optional.empty();
        }

        LocalDate data = momento.toLocalDate();
        LocalTime hora = momento.toLocalTime();
        if (ehDiaUtil(momento.getDayOfWeek())) {
            if (hora.isBefore(ABERTURA_MANHA)) {
                return Optional.of(data.atTime(ABERTURA_MANHA));
            }
            if (hora.isBefore(ABERTURA_TARDE)) {
                return Optional.of(data.atTime(ABERTURA_TARDE));
            }
        }

        LocalDate proximoDiaUtil = data.plusDays(1);
        while (!ehDiaUtil(proximoDiaUtil.getDayOfWeek())) {
            proximoDiaUtil = proximoDiaUtil.plusDays(1);
        }
        return Optional.of(proximoDiaUtil.atTime(ABERTURA_MANHA));
    }

    private static boolean ehDiaUtil(DayOfWeek dia) {
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY;
    }
}
