package br.com.mdautoeletrica;

import br.com.mdautoeletrica.infrastructure.config.EmailOsProperties;
import br.com.mdautoeletrica.infrastructure.config.GroqProperties;
import br.com.mdautoeletrica.infrastructure.config.WhatsappProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({GroqProperties.class, EmailOsProperties.class,
        WhatsappProperties.class})
public class AutoEletricaAiAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutoEletricaAiAgentApplication.class, args);
    }
}
