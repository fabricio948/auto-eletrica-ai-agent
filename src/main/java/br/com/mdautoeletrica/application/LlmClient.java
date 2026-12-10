package br.com.mdautoeletrica.application;

import java.util.List;

/**
 * Porta de geração de resposta via LLM, independente de framework ou provedor.
 * A implementação concreta fica na camada {@code infrastructure}.
 */
public interface LlmClient {

    /**
     * Gera a resposta do assistente a partir do histórico completo da conversa.
     *
     * @param mensagens histórico em ordem cronológica, começando pela mensagem de sistema
     * @return texto gerado pelo modelo
     * @throws LlmClientException quando o provedor falha ou retorna resposta inválida
     */
    String gerarResposta(List<MensagemLlm> mensagens);
}
