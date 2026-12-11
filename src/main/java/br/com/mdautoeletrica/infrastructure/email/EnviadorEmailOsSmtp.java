package br.com.mdautoeletrica.infrastructure.email;

import br.com.mdautoeletrica.application.EnviadorEmailOs;
import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.Orcamento;
import br.com.mdautoeletrica.domain.OrdemServico;
import br.com.mdautoeletrica.domain.TipoServico;
import br.com.mdautoeletrica.infrastructure.config.EmailOsProperties;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Adaptador SMTP da porta {@link EnviadorEmailOs}, usando o {@link JavaMailSender}.
 * O resumo financeiro mostra apenas a forma de pagamento escolhida e omite
 * valores zerados, exibindo "a definir após avaliação" quando ainda não há
 * valor fechado. O envio só acontece quando a configuração está completa;
 * falhas de SMTP são propagadas para o caso de uso decidir como tratar.
 */
public final class EnviadorEmailOsSmtp implements EnviadorEmailOs {

    private static final Logger LOG = LoggerFactory.getLogger(EnviadorEmailOsSmtp.class);
    private static final DateTimeFormatter FORMATO_AGENDAMENTO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final String ASSUNTO = "Confirmação da Ordem de Serviço %s — MD Auto Elétrica";
    private static final String VALOR_A_DEFINIR =
            "Valor do serviço: a definir após avaliação na oficina.";
    private static final String CORPO = """
            Olá, %s!

            Sua Ordem de Serviço %s foi registrada na MD Auto Elétrica.

            Veículo: %s
            Serviço: %s
            Tipo de atendimento: %s
            Agendamento: %s
            %sForma de pagamento: %s
            %s
            %s

            Oficina: Rua Liro Teles, São Mateus, SP (perto do Atacadão).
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
        String linhaEndereco = ordemServico.temEnderecoAtendimento()
                ? "Endereço de atendimento: "
                        + ordemServico.enderecoAtendimento().resumo() + "\n"
                : "";
        mensagem.setText(CORPO.formatted(
                cliente.nome(),
                ordemServico.id(),
                ordemServico.veiculo(),
                ordemServico.descricaoServico(),
                ordemServico.tipoServico(),
                ordemServico.agendadoPara().format(FORMATO_AGENDAMENTO),
                linhaEndereco,
                ordemServico.formaPagamento().descricao(),
                resumoValores(ordemServico),
                observacoes(ordemServico)));
        mailSender.send(mensagem);
        LOG.info("Confirmação da OS {} enviada para {}.", ordemServico.id(), cliente.email());
    }

    /**
     * Monta o resumo financeiro conforme a forma de pagamento escolhida.
     * Sem valor fechado, não exibe totais zerados nem a forma não escolhida.
     */
    private static String resumoValores(OrdemServico ordemServico) {
        Orcamento orcamento = ordemServico.orcamento();
        FormaPagamento forma = ordemServico.formaPagamento();
        BigDecimal total = orcamento.totalPara(forma);
        if (total.signum() <= 0) {
            return VALOR_A_DEFINIR;
        }

        BigDecimal valorServico = switch (forma) {
            case PIX -> orcamento.valorPix();
            case CARTAO -> orcamento.valorCartao();
        };
        List<String> linhas = new ArrayList<>();
        if (valorServico.signum() > 0) {
            linhas.add("Valor do serviço: " + moeda(valorServico));
        }
        if (orcamento.taxaSocorro().signum() > 0) {
            linhas.add("Taxa de deslocamento: " + moeda(orcamento.taxaSocorro()));
        }
        if (orcamento.acrescimoParafusoSuporte()) {
            linhas.add("Acréscimo por parafuso/suporte: "
                    + moeda(orcamento.valorAcrescimoParafusoSuporte()));
        }
        switch (forma) {
            case PIX -> linhas.add("Total no Pix (à vista, sem juros): " + moeda(total));
            case CARTAO -> {
                linhas.add("Condição de pagamento: " + forma.condicao() + ".");
                linhas.add("Total no Cartão: " + moeda(total));
            }
        }
        return String.join("\n", linhas);
    }

    private static String observacoes(OrdemServico ordemServico) {
        List<String> linhas = new ArrayList<>();
        linhas.add("Observações:");
        if (ordemServico.tipoServico() == TipoServico.SOCORRO) {
            linhas.add("- No socorro na rua trabalhamos apenas com peça nova. Peça usada ou "
                    + "reparo tem valor de referência da metade do novo (ex.: motor de partida "
                    + "novo R$ 1.200,00; usado ou reparo R$ 600,00) e depende de "
                    + "disponibilidade/avaliação na oficina.");
            linhas.add("- Eventual troca de parafuso ou periférico será avaliada e cobrada pelo "
                    + "profissional no local mediante avaliação.");
            linhas.add("- Prazo de chegada: até 1h30. Cancelamento: até 30 minutos antes do "
                    + "prazo final de chegada; após esse limite, é cobrada a taxa de "
                    + "deslocamento de R$ 50,00.");
        } else {
            linhas.add("- Cancelamento: até 3 horas antes do horário agendado.");
        }
        return String.join("\n", linhas);
    }

    private static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %,.2f", valor);
    }
}
