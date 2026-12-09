package br.com.mdautoeletrica.cli;

import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.LlmClientException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Interface de chat interativa no terminal. Conversa apenas com a camada
 * {@code application} através do {@link AtendimentoService}, sem conhecer
 * detalhes de infraestrutura (provedor de LLM, HTTP etc.).
 */
@Component
public class ChatCliRunner implements CommandLineRunner {

    private static final String PROMPT_USUARIO = "Você: ";
    private static final String PREFIXO_AGENTE = "Agente: ";
    private static final Set<String> COMANDOS_DE_SAIDA = Set.of("sair", "exit");
    private static final String MENSAGEM_ATE_LOGO = "Atendimento encerrado. Até logo!";

    private final AtendimentoService atendimentoService;

    public ChatCliRunner(AtendimentoService atendimentoService) {
        this.atendimentoService = Objects.requireNonNull(atendimentoService,
                "atendimentoService não pode ser nulo");
    }

    @Override
    public void run(String... args) {
        BufferedReader entrada = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintWriter saida = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
        iniciar(entrada, saida);
    }

    /**
     * Executa o loop de conversa, lendo mensagens de {@code entrada} e
     * escrevendo as respostas em {@code saida}. Encerra com os comandos
     * {@code sair}/{@code exit} ou quando o fluxo de entrada termina (EOF).
     */
    void iniciar(BufferedReader entrada, PrintWriter saida) {
        Objects.requireNonNull(entrada, "entrada não pode ser nula");
        Objects.requireNonNull(saida, "saida não pode ser nula");

        saida.println("=== MD Auto Elétrica — Assistente Virtual ===");
        saida.println("Digite sua mensagem ou 'sair' para encerrar.");
        saida.println();

        try {
            while (true) {
                saida.print(PROMPT_USUARIO);
                saida.flush();

                String linha = entrada.readLine();
                if (linha == null) {
                    break;
                }

                String mensagem = linha.trim();
                if (mensagem.isEmpty()) {
                    continue;
                }
                if (COMANDOS_DE_SAIDA.contains(mensagem.toLowerCase(Locale.ROOT))) {
                    break;
                }

                responder(mensagem, saida);
                saida.println();
            }
        } catch (IOException e) {
            saida.println();
            saida.println("Não foi possível ler a entrada do terminal: " + e.getMessage());
        }

        saida.println(MENSAGEM_ATE_LOGO);
        saida.flush();
    }

    private void responder(String mensagem, PrintWriter saida) {
        try {
            String resposta = atendimentoService.responder(mensagem);
            saida.println(PREFIXO_AGENTE + resposta);
        } catch (LlmClientException e) {
            saida.println(PREFIXO_AGENTE + "não consegui obter resposta agora (" + e.getMessage()
                    + "). Tente novamente em instantes.");
        }
    }
}
