package br.com.mdautoeletrica.application;

import java.util.Objects;

/**
 * Mensagem do histórico de conversa, independente de provedor de LLM.
 */
public record MensagemLlm(PapelMensagem papel, String conteudo) {

    public MensagemLlm {
        papel = Objects.requireNonNull(papel, "papel não pode ser nulo");
        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException("conteudo não pode ser vazio");
        }
        conteudo = conteudo.trim();
    }

    public static MensagemLlm sistema(String conteudo) {
        return new MensagemLlm(PapelMensagem.SISTEMA, conteudo);
    }

    public static MensagemLlm usuario(String conteudo) {
        return new MensagemLlm(PapelMensagem.USUARIO, conteudo);
    }

    public static MensagemLlm assistente(String conteudo) {
        return new MensagemLlm(PapelMensagem.ASSISTENTE, conteudo);
    }
}
