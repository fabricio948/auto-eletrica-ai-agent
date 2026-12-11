package br.com.mdautoeletrica.infrastructure.email;

import br.com.mdautoeletrica.application.EnviadorEmailOs;
import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.infrastructure.config.EmailOsProperties;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Adaptador SMTP da porta {@link EnviadorEmailOs}, usando o {@link JavaMailSender}.
 * O envio só acontece quando a configuração está completa; falhas de SMTP são
 * propagadas para o caso de uso decidir como tratar.
 */
public final class EnviadorEmailOsSmtp implements EnviadorEmailOs {

    private static final Logger LOG = LoggerFactory.getLogger(EnviadorEmailOsSmtp.class);
    private static final DateTimeFormatter FORMATO_AGENDAMENTO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final String ASSUNTO = "Confirmação da Ordem de Serviço %s — MD Auto Elétrica";
    private static final String CORPO = """
            Olá, %s!

            Sua Ordem de Serviço %s foi registrada na MD Auto Elétrica.

            Veículo: %s
            Serviço: %s
            Tipo de atendimento: %s
            Agendamento: %s
            Forma de pagamento: %s
            Total no Pix: %s
            Total no Cartão: %s

            Endereço: Rua Liro Teles, São Mateus, SP (perto do Atacadão).
            Contato: (51) 9911-5355.

            Esta mensagem foi gerada automaticamente. Em caso de dúvida, fale com a equipe.
            """;

    private final EmailOsProperties properties;
    private final JavaMailSender mailSender;

    public EnviadorEmailOsSmtp(EmailOsProperties properties, JavaMailSender mailSender) {
        this.properties = Objects.requireNonNull(properties, "properties não pode ser nulo");
        this.mailSender = Objects.requireNonNull(mailSender, "mailSender não pode ser nulo");
    }

    @Override
    public boolean habilitado() {
        return properties.configurado();
    }

    @Override
    public void enviarConfirmacao(Cliente cliente, OrdemServico ordemServico) {
        Objects.requireNonNull(cliente, "cliente não pode ser nulo");
        Objects.requireNonNull(ordemServico, "ordemServico não pode ser nulo");
        if (!habilitado()) {
            LOG.warn("Confirmação por e-mail não configurada; OS {} não notificada.",
                    ordemServico.id());
            return;
        }

        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(properties.remetente());
        mensagem.setTo(cliente.email());
        mensagem.setSubject(ASSUNTO.formatted(ordemServico.id()));
        mensagem.setText(CORPO.formatted(
                cliente.nome(),
                ordemServico.id(),
                ordemServico.veiculo(),
                ordemServico.descricaoServico(),
                ordemServico.tipoServico(),
                ordemServico.agendadoPara().format(FORMATO_AGENDAMENTO),
                ordemServico.formaPagamento(),
                moeda(ordemServico.orcamento().totalPix()),
                moeda(ordemServico.orcamento().totalCartao())));
        mailSender.send(mensagem);
        LOG.info("Confirmação da OS {} enviada para {}.", ordemServico.id(), cliente.email());
    }

    private static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %.2f", valor);
    }
}
