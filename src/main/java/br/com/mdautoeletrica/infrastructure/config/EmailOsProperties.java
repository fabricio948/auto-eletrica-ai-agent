package br.com.mdautoeletrica.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do envio de e-mail de confirmação de OS, mapeada a partir das
 * variáveis de ambiente definidas em {@code application.yml}
 * (prefixo {@code email.os}).
 *
 * <p>O envio só é considerado ativo quando a flag {@code habilitado} está
 * ligada e host e remetente estão preenchidos; configuração incompleta é
 * tratada como envio desabilitado, sem impedir a abertura da OS.</p>
 *
 * @param habilitado liga ou desliga o envio (padrão: {@code false})
 * @param remetente  endereço de origem das mensagens
 * @param host       host SMTP
 * @param porta      porta SMTP (padrão: {@value #PORTA_PADRAO})
 * @param usuario    usuário de autenticação SMTP (opcional em relays sem auth)
 * @param senha      senha de autenticação SMTP
 * @param starttls   habilita STARTTLS (padrão: {@code true})
 */
@ConfigurationProperties(prefix = "email.os")
public record EmailOsProperties(
        boolean habilitado,
        String remetente,
        String host,
        Integer porta,
        String usuario,
        String senha,
        Boolean starttls) {

    public static final int PORTA_PADRAO = 587;

    public EmailOsProperties {
        remetente = normalizar(remetente);
        host = normalizar(host);
        usuario = normalizar(usuario);
        senha = senha == null ? "" : senha;
        porta = porta == null || porta <= 0 ? PORTA_PADRAO : porta;
        starttls = starttls == null || starttls;
    }

    /** {@code true} apenas quando habilitado e com host e remetente preenchidos. */
    public boolean configurado() {
        return habilitado && !host.isBlank() && !remetente.isBlank();
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
