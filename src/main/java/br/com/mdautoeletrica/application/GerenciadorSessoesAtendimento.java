package br.com.mdautoeletrica.application;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mantém uma sessão de atendimento por número de telefone, isolando o
 * histórico de conversa entre diferentes remetentes do WhatsApp.
 */
public final class GerenciadorSessoesAtendimento {

    private final AtendimentoService atendimentoService;
    private final Map<String, SessaoAtendimento> sessoes = new ConcurrentHashMap<>();

    public GerenciadorSessoesAtendimento(AtendimentoService atendimentoService) {
        this.atendimentoService = Objects.requireNonNull(atendimentoService,
                "atendimentoService não pode ser nulo");
    }

    /**
     * Retorna a sessão existente do telefone ou cria uma nova, já vinculada ao
     * número para identificação do cliente na abertura de OS.
     */
    public SessaoAtendimento obterOuCriar(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            throw new IllegalArgumentException("telefone não pode ser vazio");
        }
        String chave = telefone.strip();
        return sessoes.computeIfAbsent(chave, atendimentoService::iniciarSessao);
    }
}
