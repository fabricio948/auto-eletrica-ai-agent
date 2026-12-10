package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HorarioComercialTest {

    @ParameterizedTest(name = "{0} às {1} -> aberto={2}")
    @CsvSource({
            "MONDAY, 07:59, false",
            "MONDAY, 08:00, true",
            "TUESDAY, 11:59, true",
            "WEDNESDAY, 12:00, false",
            "WEDNESDAY, 12:30, false",
            "WEDNESDAY, 13:00, false",
            "THURSDAY, 13:29, false",
            "FRIDAY, 13:30, true",
            "FRIDAY, 17:59, true",
            "FRIDAY, 18:00, false",
            "FRIDAY, 18:30, false",
            "SATURDAY, 10:00, false",
            "SUNDAY, 14:00, false"
    })
    void deveVerificarHorarioComercial(DayOfWeek dia, LocalTime hora, boolean esperado) {
        assertEquals(esperado, HorarioComercial.estaAberto(dia, hora));
    }

    @Test
    void deveConsiderarAbertoEmDiaUtilComLocalDateTime() {
        // 2024-01-01 foi uma segunda-feira
        LocalDateTime segundaAsDez = LocalDateTime.of(2024, 1, 1, 10, 0);

        assertTrue(HorarioComercial.estaAberto(segundaAsDez));
    }

    @Test
    void deveConsiderarFechadoNoFimDeSemanaComLocalDateTime() {
        // 2024-01-06 foi um sábado
        LocalDateTime sabadoAsDez = LocalDateTime.of(2024, 1, 6, 10, 0);

        assertFalse(HorarioComercial.estaAberto(sabadoAsDez));
    }

    @ParameterizedTest(name = "{0} -> reabre em {1}")
    @CsvSource({
            "2026-12-14T07:00, 2026-12-14T08:00",
            "2026-12-14T12:00, 2026-12-14T13:30",
            "2026-12-14T12:30, 2026-12-14T13:30",
            "2026-12-14T13:29, 2026-12-14T13:30",
            "2026-12-18T18:00, 2026-12-21T08:00",
            "2026-12-18T22:00, 2026-12-21T08:00",
            "2026-12-19T10:00, 2026-12-21T08:00",
            "2026-12-20T20:00, 2026-12-21T08:00"
    })
    void deveCalcularProximaAbertura(LocalDateTime momento, LocalDateTime esperado) {
        assertEquals(Optional.of(esperado), HorarioComercial.proximaAbertura(momento));
    }

    @Test
    void naoDeveIndicarProximaAberturaQuandoJaEstaAberto() {
        assertTrue(HorarioComercial.proximaAbertura(
                LocalDateTime.of(2026, 12, 14, 8, 0)).isEmpty());
        assertTrue(HorarioComercial.proximaAbertura(
                LocalDateTime.of(2026, 12, 14, 13, 30)).isEmpty());
        assertTrue(HorarioComercial.proximaAbertura(
                LocalDateTime.of(2026, 12, 14, 17, 59)).isEmpty());
    }

    @Test
    void deveRecusarValoresNulos() {
        assertThrows(NullPointerException.class,
                () -> HorarioComercial.estaAberto((LocalDateTime) null));
        assertThrows(NullPointerException.class,
                () -> HorarioComercial.estaAberto(null, LocalTime.NOON));
        assertThrows(NullPointerException.class,
                () -> HorarioComercial.estaAberto(DayOfWeek.MONDAY, null));
        assertThrows(NullPointerException.class,
                () -> HorarioComercial.proximaAbertura(null));
    }
}
