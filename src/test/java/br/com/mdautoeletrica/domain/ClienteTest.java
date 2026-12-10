package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ClienteTest {

    @Test
    void deveCriarClienteNovoComIdZeroENormalizarEmail() {
        Cliente cliente = Cliente.novo("  Maria Silva  ", " 11 99999-0000 ",
                "  Maria.Silva@Exemplo.COM ");

        assertEquals(0, cliente.id());
        assertEquals("Maria Silva", cliente.nome());
        assertEquals("11 99999-0000", cliente.telefone());
        assertEquals("maria.silva@exemplo.com", cliente.email());
    }

    @Test
    void deveRecusarCamposObrigatoriosVazios() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo(" ", "11 99999-0000", "maria@exemplo.com")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", " ", "maria@exemplo.com")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", " ")));
    }

    @Test
    void deveRecusarCamposNulos() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> Cliente.novo(null, "11 99999-0000", "maria@exemplo.com")),
                () -> assertThrows(NullPointerException.class,
                        () -> Cliente.novo("Maria", null, "maria@exemplo.com")),
                () -> assertThrows(NullPointerException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", null)));
    }

    @Test
    void deveRecusarEmailComFormatoInvalido() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", "maria")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", "maria@")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", "@exemplo.com")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Cliente.novo("Maria", "11 99999-0000", "maria exemplo.com")));
    }

    @Test
    void deveRecusarIdNegativo() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente(-1, "Maria", "11 99999-0000", "maria@exemplo.com"));
    }
}
