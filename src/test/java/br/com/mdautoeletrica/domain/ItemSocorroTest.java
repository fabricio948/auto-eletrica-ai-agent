package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ItemSocorroTest {

    @Test
    void deveExporValoresDeReferenciaDeRua() {
        assertAll(
                () -> assertValor("500.00", ItemSocorro.BATERIA.valorReferencia()),
                () -> assertValor("1200.00", ItemSocorro.MOTOR_DE_PARTIDA.valorReferencia()),
                () -> assertValor("1000.00", ItemSocorro.ALTERNADOR.valorReferencia()),
                () -> assertValor("110.00", ItemSocorro.CORREIAS.valorReferencia()),
                () -> assertValor("50.00", ItemSocorro.TAXA_DESLOCAMENTO),
                () -> assertValor("120.00", ItemSocorro.ACRESCIMO_PARAFUSO_SUPORTE));
    }

    @Test
    void deveSomarDeslocamentoEAscrescimo() {
        assertAll(
                () -> assertValor("550.00", ItemSocorro.BATERIA.totalComDeslocamento()),
                () -> assertValor("670.00",
                        ItemSocorro.BATERIA.totalComDeslocamentoEAcrescimo()),
                () -> assertValor("1250.00",
                        ItemSocorro.MOTOR_DE_PARTIDA.totalComDeslocamento()),
                () -> assertValor("1050.00", ItemSocorro.ALTERNADOR.totalComDeslocamento()),
                () -> assertValor("160.00", ItemSocorro.CORREIAS.totalComDeslocamento()));
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual),
                () -> "esperado " + esperado + ", mas foi " + atual);
    }
}
