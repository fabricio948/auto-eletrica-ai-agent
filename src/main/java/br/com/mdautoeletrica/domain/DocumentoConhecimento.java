package br.com.mdautoeletrica.domain;

import java.util.Objects;

/**
 * Documento da base de conhecimento da MD Auto Elétrica, usado na recuperação
 * (RAG) para dar contexto ao modelo de linguagem.
 *
 * <p>O {@code id} é gerado pela persistência; use {@link #novo(String, String, String)}
 * para documentos ainda não salvos ({@code id} igual a zero).</p>
 */
public record DocumentoConhecimento(long id, String titulo, String categoria, String conteudo) {

    public DocumentoConhecimento {
        if (id < 0) {
            throw new IllegalArgumentException("id não pode ser negativo: " + id);
        }
        titulo = exigirTexto(titulo, "titulo");
        categoria = exigirTexto(categoria, "categoria");
        conteudo = exigirTexto(conteudo, "conteudo");
    }

    /** Cria um documento ainda não persistido, com id reservado ({@code 0}). */
    public static DocumentoConhecimento novo(String titulo, String categoria, String conteudo) {
        return new DocumentoConhecimento(0, titulo, categoria, conteudo);
    }

    private static String exigirTexto(String valor, String campo) {
        Objects.requireNonNull(valor, campo + " não pode ser nulo");
        if (valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ser vazio");
        }
        return valor.trim();
    }
}
