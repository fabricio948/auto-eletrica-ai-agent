package br.com.mdautoeletrica.infrastructure.config;

import br.com.mdautoeletrica.application.AgendamentoService;
import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.BaseConhecimentoRepository;
import br.com.mdautoeletrica.application.ClienteRepository;
import br.com.mdautoeletrica.application.ConsultaBaseConhecimentoService;
import br.com.mdautoeletrica.application.ConsultaOrdensServicoService;
import br.com.mdautoeletrica.application.EnviadorEmailOs;
import br.com.mdautoeletrica.application.EnviadorMensagemWhatsapp;
import br.com.mdautoeletrica.application.GerenciadorSessoesAtendimento;
import br.com.mdautoeletrica.application.LlmClient;
import br.com.mdautoeletrica.application.OrdemServicoRepository;
import br.com.mdautoeletrica.application.ProcessadorMensagemWhatsapp;
import br.com.mdautoeletrica.infrastructure.email.EnviadorEmailOsSmtp;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Properties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.web.client.RestClient;

/**
 * Registro dos beans de infraestrutura que conectam as camadas
 * {@code application} e {@code domain} ao Spring.
 */
@Configuration(proxyBeanMethods = false)
public class AgentConfiguration {

    @Bean
    RestClient groqRestClient(GroqProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Bean
    RestClient whatsappRestClient(WhatsappProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.apiUrl())
                .build();
    }

    @Bean
    Clock clock() {
        // Fuso comercial da MD Auto Elétrica, independente do timezone do host/container.
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    AtendimentoService atendimentoService(LlmClient llmClient, AgendamentoService agendamentoService,
                                          BaseConhecimentoRepository baseConhecimento, Clock clock) {
        return new AtendimentoService(llmClient, agendamentoService, baseConhecimento, clock);
    }

    @Bean
    ConsultaBaseConhecimentoService consultaBaseConhecimentoService(
            BaseConhecimentoRepository baseConhecimento) {
        return new ConsultaBaseConhecimentoService(baseConhecimento);
    }

    @Bean
    AgendamentoService agendamentoService(OrdemServicoRepository repositorio,
                                          ClienteRepository clientes,
                                          EnviadorEmailOs enviadorEmail) {
        return new AgendamentoService(repositorio, clientes, enviadorEmail);
    }

    @Bean
    EnviadorEmailOs enviadorEmailOs(EmailOsProperties properties) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(properties.host());
        mailSender.setPort(properties.porta());
        if (!properties.usuario().isBlank()) {
            mailSender.setUsername(properties.usuario());
            mailSender.setPassword(properties.senha());
        }
        mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        Properties javaMail = mailSender.getJavaMailProperties();
        javaMail.put("mail.smtp.auth", String.valueOf(!properties.usuario().isBlank()));
        javaMail.put("mail.smtp.starttls.enable", String.valueOf(properties.starttls()));

        return new EnviadorEmailOsSmtp(properties, mailSender);
    }

    @Bean
    ConsultaOrdensServicoService consultaOrdensServicoService(OrdemServicoRepository repositorio) {
        return new ConsultaOrdensServicoService(repositorio);
    }

    @Bean
    GerenciadorSessoesAtendimento gerenciadorSessoesAtendimento(
            AtendimentoService atendimentoService) {
        return new GerenciadorSessoesAtendimento(atendimentoService);
    }

    @Bean
    ProcessadorMensagemWhatsapp processadorMensagemWhatsapp(
            GerenciadorSessoesAtendimento sessoes, EnviadorMensagemWhatsapp enviador) {
        return new ProcessadorMensagemWhatsapp(sessoes, enviador);
    }
}
