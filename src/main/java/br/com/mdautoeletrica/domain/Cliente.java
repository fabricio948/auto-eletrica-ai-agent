package br.com.mdautoeletrica.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Cliente leve da MD Auto Elétrica, identificado por nome, telefone e e-mail.
 * Não solicita nem armazena documentos como CPF.
 *
 * <p>O {@code id} é gerado pela persistência; use {@link #novo(String, String, String)}
 * para clientes ainda não salvos ({@code id} igual a zero).</p>
 */
public record Cliente(long id, String nome, String telefone, String email) {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public Cliente {
        if (id < 0) {
            throw new IllegalArgumentException("id não pode ser negativo: " + id);
        }
        nome = exigirTexto(nome, "nome");
        telefone = exigirTexto(telefone, "telefone");
        email = exigirTexto(email, "email").toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("email inválido: " + email);
        }
    }

    /** Cria um cliente ainda não persistido, com id reservado ({@code 0}). */
    public static Cliente novo(String nome, String telefone, String email) {
        return new Cliente(0, nome, telefone, email);
    }

    private static String exigirTexto(String valor, String campo) {
        Objects.requireNonNull(valor, campo + " não pode ser nulo");
        if (valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ser vazio");
        }
        return valor.trim();
    }
}
