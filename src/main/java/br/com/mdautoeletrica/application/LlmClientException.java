package br.com.mdautoeletrica.application;

/**
 * Falha ao obter resposta do provedor de LLM.
 */
public class LlmClientException extends RuntimeException {

    public LlmClientException(String message) {
        super(message);
    }

    public LlmClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
