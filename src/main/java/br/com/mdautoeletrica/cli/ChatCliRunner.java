package br.com.mdautoeletrica.cli;

import br.com.mdautoeletrica.application.AtendimentoService;
import br.com.mdautoeletrica.application.ConsultaOrdensServicoService;
import br.com.mdautoeletrica.application.LlmClientException;
import br.com.mdautoeletrica.application.RespostaAtendimento;
import br.com.mdautoeletrica.application.SessaoAtendimento;
import br.com.mdautoeletrica.domain.OrdemServico;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Interface de chat interativa no terminal. Conversa apenas com a camada
 * {@code application}, mantendo uma sessão com histórico e oferecendo o
 * comando {@code /os} para consultar as Ordens de Serviço persistidas.
 */
@Component
public class ChatCliRunner implements CommandLineRunner {

    private static final String PROMPT_USUARIO = "Você: ";
    private static final String PREFIXO_AGENTE = "Agente: ";
    private static final String COMANDO_LISTAR_OS = "/os";
    private static final Set<String> COMANDOS_DE_SAIDA = Set.of("sair", "exit");
    private static final String MENSAGEM_ATE_LOGO = "Atendimento encerrado. Até logo!";
    private static final DateTimeFormatter FORMATO_AGENDAMENTO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AtendimentoService atendimentoService;
    private final ConsultaOrdensServicoService consultaOrdensServicoService;

    public ChatCliRunner(AtendimentoService atendimentoService,
                         ConsultaOrdensServicoService consultaOrdensServicoService) {
        this.atendimentoService = Objects.requireNonNull(atendimentoService,
                "atendimentoService não pode ser nulo");
        this.consultaOrdensServicoService = Objects.requireNonNull(consultaOrdensServicoService,
                "consultaOrdensServicoService não pode ser nulo");
    }

    @Override
    public void run(String... args) {
        BufferedReader entrada = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintWriter saida = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
        iniciar(entrada, saida, atendimentoService.iniciarSessao());
    }

    /**
     * Executa o loop de conversa. Encerra com {@code sair}/{@code exit} ou EOF;
     * {@code /os} lista as ordens de serviço registradas.
     */
    void iniciar(BufferedReader entrada, PrintWriter saida, SessaoAtendimento sessao) {
        Objects.requireNonNull(entrada, "entrada não pode ser nula");
        Objects.requireNonNull(saida, "saida não pode ser nula");
        Objects.requireNonNull(sessao, "sessao não pode ser nula");

        saida.println("=== MD Auto Elétrica — Assistente Virtual ===");
        saida.println("Digite sua mensagem, '/os' para listar ordens de serviço"
                + " ou 'sair' para encerrar.");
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
                String comando = mensagem.toLowerCase(Locale.ROOT);
                if (COMANDOS_DE_SAIDA.contains(comando)) {
                    break;
                }
                if (COMANDO_LISTAR_OS.equals(comando)) {
                    listarOrdensServico(saida);
                } else {
                    responder(sessao, mensagem, saida);
                }
                saida.println();
            }
        } catch (IOException e) {
            saida.println();
            saida.println("Não foi possível ler a entrada do terminal: " + e.getMessage());
        }

        saida.println(MENSAGEM_ATE_LOGO);
        saida.flush();
    }

    private void responder(SessaoAtendimento sessao, String mensagem, PrintWriter saida) {
        try {
            RespostaAtendimento resposta = sessao.enviar(mensagem);
            saida.println(PREFIXO_AGENTE + resposta.texto());
        } catch (LlmClientException e) {
            saida.println(PREFIXO_AGENTE + "não consegui obter resposta agora (" + e.getMessage()
                    + "). Tente novamente em instantes.");
        }
    }

    private void listarOrdensServico(PrintWriter saida) {
        List<OrdemServico> ordens = consultaOrdensServicoService.listar();
        if (ordens.isEmpty()) {
            saida.println("Nenhuma ordem de serviço registrada.");
            return;
        }
        saida.println("Ordens de serviço registradas:");
        for (OrdemServico os : ordens) {
            saida.println("  %s | %s | %s | %s | %s | Pix %s | Cartão %s".formatted(
                    os.id(),
                    os.status(),
                    os.agendadoPara().format(FORMATO_AGENDAMENTO),
                    os.clienteNome(),
                    os.tipoServico(),
                    moeda(os.orcamento().totalPix()),
                    moeda(os.orcamento().totalCartao())));
        }
    }

    private static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %.2f", valor);
    }
}
