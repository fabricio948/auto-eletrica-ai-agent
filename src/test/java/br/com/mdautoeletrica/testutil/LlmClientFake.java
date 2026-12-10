package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.LlmClient;
import br.com.mdautoeletrica.application.LlmClientException;
import br.com.mdautoeletrica.application.MensagemLlm;
import java.util.ArrayList;
import java.util.List;

/**
 * LLM fake com respostas roteirizadas; repete a última resposta quando o
 * roteiro termina e pode falhar em uma chamada específica (1-based).
 */
public final class LlmClientFake implements LlmClient {

    private final List<String> respostas;
    private final int falharNaChamada;
    private final List<List<MensagemLlm>> chamadas = new ArrayList<>();
    private int indice;

    public LlmClientFake(String... respostas) {
        this(-1, respostas);
    }

    public LlmClientFake(int falharNaChamada, String... respostas) {
        this.falharNaChamada = falharNaChamada;
        this.respostas = List.of(respostas);
    }

    @Override
    public String gerarResposta(List<MensagemLlm> mensagens) {
        chamadas.add(List.copyOf(mensagens));
        if (chamadas.size() == falharNaChamada) {
            throw new LlmClientException("Falha simulada");
        }
        if (respostas.isEmpty()) {
            return "resposta padrão";
        }
        int posicao = Math.min(indice, respostas.size() - 1);
        indice++;
        return respostas.get(posicao);
    }

    public List<List<MensagemLlm>> chamadas() {
        return List.copyOf(chamadas);
    }

    public List<MensagemLlm> ultimaChamada() {
        return chamadas.getLast();
    }
}
