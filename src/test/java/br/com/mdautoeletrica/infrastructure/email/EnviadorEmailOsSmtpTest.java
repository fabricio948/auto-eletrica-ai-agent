package br.com.mdautoeletrica.infrastructure.email;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.EnderecoAtendimento;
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
    private static final LocalDateTime AGENDAMENTO =
            LocalDateTime.of(2026, 12, 14, 10, 0);
    private static final EnderecoAtendimento ENDERECO = new EnderecoAtendimento(
            "Rua das Flores", "123", "12345-678", "Perto da praça");

    @Test
    void deveEnviarConfirmacaoComApenasOsValoresDaFormaEscolhida() {
        SimpleMailMessage mensagem = enviar(ordem(FormaPagamento.PIX, TipoServico.OFICINA,
                Orcamento.para(new BigDecimal("100.00"), new BigDecimal("110.00"),
                        TipoServico.OFICINA)));

        assertEquals("no-reply@mdautoeletrica.com.br", mensagem.getFrom());
        assertArrayEquals(new String[]{"maria@exemplo.com"}, mensagem.getTo());
        assertTrue(mensagem.getSubject().contains("OS-0042"));
        assertAll(
                () -> assertTrue(mensagem.getText().contains("Fiat Uno 2015")),
                () -> assertTrue(mensagem.getText().contains("Troca de bateria")),
                () -> assertTrue(mensagem.getText().contains("14/12/2026 às 10:00")),
                () -> assertTrue(mensagem.getText().contains("Forma de pagamento: Pix")),
                () -> assertTrue(mensagem.getText().contains("Valor do serviço: R$ 100,00")),
                () -> assertTrue(mensagem.getText()
                        .contains("Total no Pix (à vista, sem juros): R$ 100,00")),
                () -> assertFalse(mensagem.getText().contains("R$ 110,00")),
                () -> assertFalse(mensagem.getText().contains("Total no Cartão")),
                () -> assertFalse(mensagem.getText().contains("R$ 0,00")),
                () -> assertFalse(mensagem.getText().contains("Endereço de atendimento")),
                () -> assertTrue(mensagem.getText()
                        .contains("Cancelamento: até 3 horas antes")),
                () -> assertFalse(mensagem.getText().contains("peça nova")));
    }

    @Test
    void naoDeveExibirValoresZeradosEmOficinaSemValorFechado() {
        SimpleMailMessage mensagem = enviar(ordem(FormaPagamento.PIX, TipoServico.OFICINA,
                Orcamento.para(BigDecimal.ZERO, BigDecimal.ZERO, TipoServico.OFICINA)));

        assertAll(
                () -> assertTrue(mensagem.getText().contains("Forma de pagamento: Pix")),
                () -> assertTrue(mensagem.getText()
                        .contains("a definir após avaliação na oficina")),
                () -> assertFalse(mensagem.getText().contains("Total no Pix")),
                () -> assertFalse(mensagem.getText().contains("Total no Cartão")),
                () -> assertFalse(mensagem.getText().contains("R$ 0,00")));
    }

    @Test
    void deveDetalharSocorroNoPixSemMisturarCartao() {
        SimpleMailMessage mensagem = enviar(ordem(FormaPagamento.PIX, TipoServico.SOCORRO,
                Orcamento.para(new BigDecimal("500.00"), new BigDecimal("520.00"),
                        TipoServico.SOCORRO)));

        assertAll(
                () -> assertTrue(mensagem.getText().contains("Valor do serviço: R$ 500,00")),
                () -> assertTrue(mensagem.getText()
                        .contains("Taxa de deslocamento: R$ 50,00")),
                () -> assertTrue(mensagem.getText()
                        .contains("Total no Pix (à vista, sem juros): R$ 550,00")),
                () -> assertFalse(mensagem.getText().contains("Total no Cartão")),
                () -> assertFalse(mensagem.getText().contains("R$ 520,00")),
                () -> assertTrue(mensagem.getText().contains(
                        "Endereço de atendimento: Rua das Flores, 123 - CEP 12345-678 "
                                + "(referência: Perto da praça)")),
                () -> assertTrue(mensagem.getText().contains("apenas com peça nova")),
                () -> assertTrue(mensagem.getText()
                        .contains("parafuso ou periférico")),
                () -> assertTrue(mensagem.getText().contains("até 1h30")),
                () -> assertTrue(mensagem.getText().contains("30 minutos antes")));
    }

    @Test
    void deveDetalharSocorroNoCartaoComCondicaoDeParcelamento() {
        SimpleMailMessage mensagem = enviar(ordem(FormaPagamento.CARTAO, TipoServico.SOCORRO,
                Orcamento.para(new BigDecimal("1000.00"), new BigDecimal("1200.00"),
                        TipoServico.SOCORRO)));

        assertAll(
                () -> assertTrue(mensagem.getText().contains("Forma de pagamento: Cartão")),
                () -> assertTrue(mensagem.getText().contains("Condição de pagamento:")),
                () -> assertTrue(mensagem.getText().contains("em até 5x sem juros")),
                () -> assertTrue(mensagem.getText().contains("acima de 5x com juros")),
                () -> assertTrue(mensagem.getText().contains("Valor do serviço: R$ 1.200,00")),
                () -> assertTrue(mensagem.getText()
                        .contains("Total no Cartão: R$ 1.250,00")),
                () -> assertFalse(mensagem.getText().contains("Total no Pix")),
                () -> assertFalse(mensagem.getText().contains("R$ 1.000,00")));
    }

    @Test
    void deveDetalharAcrescimoDeParafusoOuSuporte() {
        SimpleMailMessage mensagem = enviar(ordem(FormaPagamento.PIX, TipoServico.SOCORRO,
                Orcamento.para(new BigDecimal("500.00"), new BigDecimal("520.00"),
                        TipoServico.SOCORRO, true)));

        assertAll(
                () -> assertTrue(mensagem.getText()
                        .contains("Acréscimo por parafuso/suporte: R$ 120,00")),
                () -> assertTrue(mensagem.getText()
                        .contains("Total no Pix (à vista, sem juros): R$ 670,00")));
    }

    @Test
    void naoDeveEnviarQuandoDesabilitado() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(false, "smtp.exemplo.com"), mailSender);

        enviador.enviarConfirmacao(CLIENTE, ordem(FormaPagamento.PIX, TipoServico.OFICINA,
                Orcamento.para(new BigDecimal("100.00"), new BigDecimal("110.00"),
                        TipoServico.OFICINA)));

        assertFalse(enviador.habilitado());
        verifyNoInteractions(mailSender);
    }

    @Test
    void naoDeveEnviarQuandoFaltarHost() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(true, ""), mailSender);

        enviador.enviarConfirmacao(CLIENTE, ordem(FormaPagamento.PIX, TipoServico.OFICINA,
                Orcamento.para(new BigDecimal("100.00"), new BigDecimal("110.00"),
                        TipoServico.OFICINA)));

        assertFalse(enviador.habilitado());
        verifyNoInteractions(mailSender);
    }

    private static SimpleMailMessage enviar(OrdemServico ordemServico) {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EnviadorEmailOsSmtp enviador = new EnviadorEmailOsSmtp(
                properties(true, "smtp.exemplo.com"), mailSender);
        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        enviador.enviarConfirmacao(CLIENTE, ordemServico);

        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }

    private static OrdemServico ordem(FormaPagamento formaPagamento, TipoServico tipoServico,
                                      Orcamento orcamento) {
        return new OrdemServico("OS-0042", 1, "Maria Silva", "11 99999-0000",
                "Fiat Uno 2015", "Troca de bateria", tipoServico, formaPagamento,
                orcamento, AGENDAMENTO, StatusOrdemServico.ABERTA, ENDERECO);
    }

    private static EmailOsProperties properties(boolean habilitado, String host) {
        return new EmailOsProperties(habilitado, "no-reply@mdautoeletrica.com.br", host, 587,
                "usuario@mdautoeletrica.com.br", "senha-secreta", true);
    }
}
