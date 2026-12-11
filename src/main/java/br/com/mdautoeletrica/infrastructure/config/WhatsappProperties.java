package br.com.mdautoeletrica.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração da integração com o WhatsApp Cloud API, mapeada a partir das
 * variáveis de ambiente definidas em {@code application.yml} (prefixo
 * {@code whatsapp}).
 *
 * @param habilitado          liga/desliga o envio de mensagens
 * @param verifyToken         token usado na validação GET do webhook
 * @param accessToken         token de acesso da API da Meta
 * @param phoneNumberId       identificador do número comercial na API
 * @param apiUrl              URL base da API (padrão: {@value #API_URL_PADRAO})
 * @param testReferencePhone  quando preenchido, redireciona os envios para este número
 */
@ConfigurationProperties(prefix = "whatsapp")
public record WhatsappProperties(
        boolean habilitado,
        String verifyToken,
        String accessToken,
        String phoneNumberId,
        String apiUrl,
        String testReferencePhone) {

    public static final String API_URL_PADRAO = "https://graph.facebook.com/v21.0";

    public WhatsappProperties {
        verifyToken = normalizar(verifyToken);
        accessToken = normalizar(accessToken);
        phoneNumberId = normalizar(phoneNumberId);
        String url = normalizar(apiUrl);
        apiUrl = url.isBlank() ? API_URL_PADRAO : url;
        testReferencePhone = normalizar(testReferencePhone);
    }

    /** {@code true} quando o envio está ligado e as credenciais foram preenchidas. */
    public boolean envioConfigurado() {
        return habilitado && !accessToken.isBlank() && !phoneNumberId.isBlank();
    }

    /** {@code true} quando o token do webhook confere com o configurado. */
    public boolean tokenValido(String token) {
        return !verifyToken.isBlank() && verifyToken.equals(token);
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.strip();
    }
}
