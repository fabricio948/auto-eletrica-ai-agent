package br.com.mdautoeletrica.infrastructure.email;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.StatusOrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.infrastructure.config.EmailOsProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class EnviadorEmailOsSmtpTest {

    private static final Cliente CLIENTE = new Cliente(
            1, "Maria Silva", "11 99999-0000", "maria@exemplo.com");

    private static final OrdemServico ORDEM_SERVICO = new OrdemServico(
            "OS-0042", 1, "Maria Silva", "11 99999-0000", "Fiat Uno 2015",
            "Troca de bateria", TipoServico.OFICINA, FormaPagamento.PIX,
            Orcamento.para(new BigDecimal("100.00"), new BigDecimal("110.00"),
                    TipoServico.OFICINA),
            LocalDateTime.of(2026, 12, 14, 10, 0), StatusOrdemServico.ABERTA);

    @Test
    void deveEnviarConfirmacaoQuandoConfiguracaoEstaCompleta() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(true, "smtp.exemplo.com"), mailSender);
        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        enviador.enviarConfirmacao(CLIENTE, ORDEM_SERVICO);

        assertTrue(enviador.habilitado());
        verify(mailSender).send(captor.capture());
        SimpleMailMessage mensagem = captor.getValue();
        assertEquals("no-reply@mdautoeletrica.com.br", mensagem.getFrom());
        assertArrayEquals(new String[]{"maria@exemplo.com"}, mensagem.getTo());
        assertTrue(mensagem.getSubject().contains("OS-0042"));
        assertTrue(mensagem.getText().contains("Fiat Uno 2015"));
        assertTrue(mensagem.getText().contains("Troca de bateria"));
        assertTrue(mensagem.getText().contains("14/12/2026 às 10:00"));
        assertTrue(mensagem.getText().contains("R$ 100,00"));
        assertTrue(mensagem.getText().contains("R$ 110,00"));
    }

    @Test
    void naoDeveEnviarQuandoDesabilitado() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(false, "smtp.exemplo.com"), mailSender);

        enviador.enviarConfirmacao(CLIENTE, ORDEM_SERVICO);

        assertFalse(enviador.habilitado());
        verifyNoInteractions(mailSender);
    }

    @Test
    void naoDeveEnviarQuandoFaltarHost() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(true, ""), mailSender);

        enviador.enviarConfirmacao(CLIENTE, ORDEM_SERVICO);

        assertFalse(enviador.habilitado());
        verifyNoInteractions(mailSender);
    }

    private static EmailOsProperties properties(boolean habilitado, String host) {
        return new EmailOsProperties(habilitado, "no-reply@mdautoeletrica.com.br", host, 587,
                "usuario@mdautoeletrica.com.br", "senha-secreta", true);
    }
}
