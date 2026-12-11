package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnderecoAtendimentoTest {

    @Test
    void deveMontarResumoComPontoDeReferencia() {
        EnderecoAtendimento endereco = new EnderecoAtendimento(
                "Rua das Flores", "123", "12345-678", "Perto da praça");

        assertEquals("Rua das Flores, 123 - CEP 12345-678 (referência: Perto da praça)",
                endereco.resumo());
    }

    @Test
    void deveMontarResumoSemPontoDeReferencia() {
        EnderecoAtendimento endereco = new EnderecoAtendimento(
                "Rua das Flores", "123", "12345-678", "   ");

        assertAll(
                () -> assertEquals("Rua das Flores, 123 - CEP 12345-678", endereco.resumo()),
                () -> assertNull(endereco.pontoReferencia()));
    }

    @Test
    void deveRecusarCamposObrigatoriosVazios() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new EnderecoAtendimento(" ", "123", "12345-678", null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new EnderecoAtendimento("Rua das Flores", "", "12345-678", null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new EnderecoAtendimento("Rua das Flores", "123", null, null)));
    }
}
