package br.com.mdautoeletrica.infrastructure.config;

import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração de acesso à API da Groq, mapeada a partir das variáveis de
 * ambiente definidas em {@code application.yml} (prefixo {@code groq}).
 *
 * @param baseUrl     URL base da API (padrão: {@value #BASE_URL_PADRAO})
 * @param apiKey      chave da API, obrigatória, fornecida via {@code GROQ_API_KEY}
 * @param model       modelo de chat (padrão: {@value #MODELO_PADRAO})
 * @param temperature temperatura de amostragem entre 0 e 2 (padrão: {@value #TEMPERATURA_PADRAO})
 * @param timeout     timeout de conexão e leitura (padrão: 30 segundos)
 */
@ConfigurationProperties(prefix = "groq")
public record GroqProperties(
        String baseUrl,
        String apiKey,
        String model,
        Double temperature,
        Duration timeout) {

    public static final String BASE_URL_PADRAO = "https://api.groq.com/openai/v1";
    public static final String MODELO_PADRAO = "llama-3.3-70b-versatile";
    public static final double TEMPERATURA_PADRAO = 0.2;
    public static final Duration TIMEOUT_PADRAO = Duration.ofSeconds(30);

    public GroqProperties {
        baseUrl = (baseUrl == null || baseUrl.isBlank()) ? BASE_URL_PADRAO : baseUrl;
        model = (model == null || model.isBlank()) ? MODELO_PADRAO : model;
        temperature = (temperature == null) ? TEMPERATURA_PADRAO : temperature;
        timeout = (timeout == null) ? TIMEOUT_PADRAO : timeout;

        Objects.requireNonNull(apiKey, "groq.api-key é obrigatória; configure a variável GROQ_API_KEY");
        if (apiKey.isBlank()) {
            throw new IllegalArgumentException(
                    "groq.api-key não pode ser vazia; configure a variável GROQ_API_KEY");
        }
        if (temperature < 0 || temperature > 2) {
            throw new IllegalArgumentException("groq.temperature deve estar entre 0 e 2: " + temperature);
        }
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("groq.timeout deve ser positivo: " + timeout);
        }
    }
}
