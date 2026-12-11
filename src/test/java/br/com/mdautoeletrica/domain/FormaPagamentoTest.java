package br.com.mdautoeletrica.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FormaPagamentoTest {

    @Test
    void deveDefinirPixComoAVistaSemJuros() {
        assertEquals("Pix", FormaPagamento.PIX.descricao());
        assertTrue(FormaPagamento.PIX.condicao().contains("à vista"));
        assertTrue(FormaPagamento.PIX.condicao().contains("sem juros"));
    }

    @Test
    void deveDefinirCondicaoDeParcelamentoDoCartao() {
        assertEquals("Cartão", FormaPagamento.CARTAO.descricao());
        assertTrue(FormaPagamento.CARTAO.condicao().contains("5x sem juros"));
        assertTrue(FormaPagamento.CARTAO.condicao().contains("acima de 5x"));
        assertTrue(FormaPagamento.CARTAO.condicao().contains("juros"));
    }
}
