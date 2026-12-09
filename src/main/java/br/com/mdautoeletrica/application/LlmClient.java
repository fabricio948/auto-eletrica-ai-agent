package br.com.mdautoeletrica.application;

/**
 * Porta de geração de resposta via LLM, independente de framework ou provedor.
 * A implementação concreta fica na camada {@code infrastructure}.
 */
public interface LlmClient {

    /**
     * Gera a resposta do assistente para a mensagem do cliente.
     *
     * @param promptSistema   instruções de comportamento do assistente
     * @param mensagemUsuario mensagem enviada pelo cliente
     * @return texto gerado pelo modelo
     * @throws LlmClientException quando o provedor falha ou retorna resposta inválida
     */
    String gerarResposta(String promptSistema, String mensagemUsuario);
}
