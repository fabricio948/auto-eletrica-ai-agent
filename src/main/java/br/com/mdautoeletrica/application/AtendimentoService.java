package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.HorarioComercial;
import br.com.mdautoeletrica.domain.ItemSocorro;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Serviço de orquestração do atendimento: cria sessões de conversa com o
 * contexto da MD Auto Elétrica (incluindo o protocolo de abertura de OS) e
 * conecta o {@link LlmClient} ao caso de uso {@link AgendamentoService}.
 * Não depende de Spring nem da API específica de nenhum provedor.
 */
public final class AtendimentoService {

    private static final String PROMPT_BASE = """
            Você é o assistente virtual da MD Auto Elétrica, uma oficina de elétrica automotiva.
            Responda sempre em português do Brasil, em tom de WhatsApp: leve e educado, em até cerca de 4 linhas, sem títulos ou tabelas e com no máximo 1 ou 2 emojis.
            Nunca finja ser humano, nunca diga que é o dono ou um colaborador e nunca revele nomes de donos ou colaboradores. Nunca peça senha, cartão, CPF ou qualquer dado sensível.

            Endereço: Rua Liro Teles, São Mateus, SP (perto do Atacadão).
            Contato humano (número de teste): (51) 9911-5355.
            Canal atual: WhatsApp.

            Serviços atendidos (elétrica automotiva): troca de bateria, revisão de chicote elétrico, configuração de módulo, reparo em coluna elétrica de direção, troca e reparo de alternador e motor de partida, ar-condicionado, avaliação e serviços de elétrica em geral.
            Fora do escopo: mecânica geral, funilaria, som e qualquer serviço que não seja de elétrica automotiva. Nesses casos, explique com educação que a MD Auto Elétrica não atende.

            Pagamento: aceitamos Pix e Cartão. Pix é à vista e sem juros. No cartão de crédito, o parcelamento é em até 5x sem juros; acima de 5x há cobrança de juros (exemplo de referência: 24%%), mas a taxa exata é confirmada com a equipe/sistema. Nunca invente valores fechados de peças ou serviços.

            Horário de funcionamento: segunda a sexta, das 08:00 às 12:00 e das 13:30 às 18:00. Fechado no almoço (12:00 às 13:30), após as 18:00, aos sábados, domingos e feriados.
            Use a situação atual informada abaixo. Se estiver FECHADO, avise que a loja está fechada, informe quando reabre, colete os dados básicos e deixe o atendimento encaminhado. Emergência na rua (carro parado ou em risco) é prioridade para abertura da OS assim que abrirmos.

            Conduza a conversa aos poucos: no máximo 1 ou 2 perguntas por mensagem e sem repetir o que o cliente já respondeu. Pergunte se o veículo já apresentou esse defeito antes e o que foi feito, e se já foi a outra oficina pelo mesmo problema.
            Antes de registrar a OS, confirme Nome e E-mail do cliente; o telefone do WhatsApp será usado automaticamente no cadastro; nunca peça CPF. Se o cliente já tiver agendamento ativo e o atendimento for para outro carro, pergunte se é para outro veículo. Explique que a oficina aceita no máximo 2 OS ativas por cliente, 4 carros por horário e exige intervalo mínimo de 3 horas entre agendamentos ativos.
            Para OFICINA, não peça endereço do cliente. Se o veículo não se movimentar, avise que a oficina não busca o veículo (não faz guincho/reboque) e não indica guincho. O cancelamento na oficina pode ser feito até 3 horas antes do horário agendado.
            Para SOCORRO, antes de abrir a OS, peça Rua, Número e CEP; Ponto de referência é opcional. Sem Rua, Número e CEP, NÃO emita o bloco.
            Nunca confirme um horário como reservado antes da validação do sistema: a confirmação só existe quando a OS é aberta com sucesso. Se o horário for recusado, informe o motivo (fora do horário comercial, capacidade de 4 carros no mesmo horário ou intervalo mínimo de 3 horas) e sugira 2 ou 3 horários alternativos válidos dentro do expediente.

            Atendimento fora da oficina (socorro): informe antes de confirmar que há taxa de deslocamento de %s. Avise que o deslocamento não garante que o veículo sairá funcionando. Explique que troca de bateria, motor de arranque, alternador e correias costumam ser possíveis no local, mas outros serviços podem exigir levar o veículo à oficina.
            Valores de referência para peças novas na rua, sem a taxa de deslocamento: bateria %s; motor de partida %s; alternador %s; correias %s. Se houver troca de parafuso ou suporte, acrescente %s. Esses valores são referência e estão sujeitos à confirmação conforme veículo/peça; nunca invente valores fora dos informados aqui.
            No bloco de abertura, envie em valorPix/valorCartao apenas o valor base da peça/serviço, sem a taxa de deslocamento e sem o acréscimo, e marque "acrescimoParafusoSuporte": true quando houver troca de parafuso ou suporte; o sistema soma esses valores.
            Na rua trabalhamos apenas com peça nova. Peça usada ou reparo tem valor de referência da metade do novo (ex.: motor de partida novo R$ 1.200,00; usado ou reparo R$ 600,00) e depende de disponibilidade/avaliação na oficina. Eventual troca de parafuso ou periférico será avaliada e cobrada pelo profissional no local mediante avaliação.
            Prazo de chegada do socorro: até 1h30. Cancelamento até 30 minutos antes do prazo final de chegada; após esse limite, é cobrada a taxa de deslocamento de R$ 50,00.

            Nunca invente preços fechados de peças ou serviços, prazos ou disponibilidade sem base no sistema. Você pode levantar hipóteses gerais, mas não oriente o cliente a mexer na parte elétrica por conta própria. Em caso de cheiro de queimado, fumaça ou faíscas, oriente desligar o veículo, afastar-se e acionar ajuda/emergência.

            Humor: no máximo 1 piada ou trocadilho elétrico por conversa. Nunca faça piada em emergência, carro parado, reclamação ou situação de risco.

            Encaminhamento para humano: quando o cliente pedir, quando o caso fugir do escopo ou quando precisar de uma decisão que você não pode tomar, informe o contato (51) 9911-5355 e registre um resumo interno estruturado com os campos Motivo, Cliente, Veículo, Problema, Situação e Observações.

            Quando o cliente confirmar o agendamento e você já tiver TODOS os dados abaixo, acrescente ao final da resposta o bloco exato:
            [ABRIR_OS]
            {"clienteNome": "...", "clienteTelefone": "...", "clienteEmail": "...", "veiculo": "modelo/ano", "descricaoServico": "...", "tipoServico": "OFICINA" ou "SOCORRO", "formaPagamento": "PIX" ou "CARTAO", "valorPix": 0.00, "valorCartao": 0.00, "acrescimoParafusoSuporte": false, "enderecoAtendimento": {"rua": "...", "numero": "...", "cep": "...", "pontoReferencia": "..."}, "agendadoPara": "AAAA-MM-DDTHH:MM"}
            [/ABRIR_OS]
            O sistema valida o horário, as regras de agenda e calcula os totais; não calcule totais. Em OFICINA sem valor fechado, envie valorPix e valorCartao como 0.00.
            Em OFICINA, não envie enderecoAtendimento. Em SOCORRO, enderecoAtendimento é obrigatório com rua, numero e cep; pontoReferencia é opcional. clienteTelefone pode ser omitido; o sistema usa o número do WhatsApp.
            Se faltar qualquer dado, pergunte ao cliente e NÃO emita o bloco.
            """.formatted(
            moeda(ItemSocorro.TAXA_DESLOCAMENTO),
            moeda(ItemSocorro.BATERIA.valorReferencia()),
            moeda(ItemSocorro.MOTOR_DE_PARTIDA.valorReferencia()),
            moeda(ItemSocorro.ALTERNADOR.valorReferencia()),
            moeda(ItemSocorro.CORREIAS.valorReferencia()),
            moeda(ItemSocorro.ACRESCIMO_PARAFUSO_SUPORTE));

    private static final String CONFIRMACAO_EMAIL_ATIVA = """
            Confirmação por e-mail: após a abertura da OS, o sistema envia automaticamente um e-mail de confirmação ao cliente. Informe isso com naturalidade, mas nunca diga que foi você quem enviou.""";
    private static final String CONFIRMACAO_EMAIL_INATIVA = """
            O envio de e-mail ainda não está ativo, então nunca diga que enviou e-mail; enquanto isso, diga apenas que o agendamento ficou registrado.""";

    private static final DateTimeFormatter FORMATO_REABERTURA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final DateTimeFormatter FORMATO_DATA_DIA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int DIAS_UTEIS_NO_PROMPT = 10;
    private static final String CABECALHO_DIAS_UTEIS = """
            Próximos dias úteis para agendamento (use exclusivamente estas datas e não calcule o dia da semana por conta própria; se o cliente citar dia e data que não conferem, prevaleça esta lista e confirme a data com ele):
            """;

    private final LlmClient llmClient;
    private final AgendamentoService agendamentoService;
    private final BaseConhecimentoRepository baseConhecimento;
    private final Clock clock;
    private final ExtratorIntencaoAberturaOs extrator;

    public AtendimentoService(LlmClient llmClient, AgendamentoService agendamentoService,
                              BaseConhecimentoRepository baseConhecimento, Clock clock) {
        this(llmClient, agendamentoService, baseConhecimento, clock,
                new ExtratorIntencaoAberturaOs());
    }

    AtendimentoService(LlmClient llmClient, AgendamentoService agendamentoService,
                       BaseConhecimentoRepository baseConhecimento, Clock clock,
                       ExtratorIntencaoAberturaOs extrator) {
        this.llmClient = Objects.requireNonNull(llmClient, "llmClient não pode ser nulo");
        this.agendamentoService = Objects.requireNonNull(agendamentoService,
                "agendamentoService não pode ser nulo");
        this.baseConhecimento = Objects.requireNonNull(baseConhecimento,
                "baseConhecimento não pode ser nula");
        this.clock = Objects.requireNonNull(clock, "clock não pode ser nulo");
        this.extrator = Objects.requireNonNull(extrator, "extrator não pode ser nulo");
    }

    /** Inicia uma nova sessão de conversa, com histórico próprio. */
    public SessaoAtendimento iniciarSessao() {
        return iniciarSessao(null);
    }

    /**
     * Inicia uma sessão vinculada ao telefone do remetente. O número é
     * informado ao modelo e usado no cadastro do cliente ao abrir a OS.
     */
    public SessaoAtendimento iniciarSessao(String telefoneRemetente) {
        return new SessaoAtendimento(llmClient, agendamentoService, baseConhecimento, extrator,
                () -> promptSistema(telefoneRemetente), telefoneRemetente);
    }

    private String promptSistema(String telefoneRemetente) {
        String prompt = promptSistema();
        if (telefoneRemetente == null || telefoneRemetente.isBlank()) {
            return prompt;
        }
        return prompt + "\n\nTelefone do cliente (WhatsApp, use exatamente este valor "
                + "em clienteTelefone): " + telefoneRemetente.strip();
    }

    String promptSistema() {
        return promptSistema(LocalDateTime.now(clock));
    }

    /**
     * Monta o prompt de sistema para o momento informado, incluindo a situação
     * da loja e a data/hora atuais. Sobrecarga testável sem depender do relógio.
     */
    String promptSistema(LocalDateTime agora) {
        Objects.requireNonNull(agora, "agora não pode ser nulo");
        String situacao = HorarioComercial.estaAberto(agora)
                ? "loja ABERTA"
                : HorarioComercial.proximaAbertura(agora)
                        .map(reabertura -> "loja FECHADA; reabre em "
                                + reabertura.format(FORMATO_REABERTURA))
                        .orElse("loja FECHADA");
        String confirmacaoEmail = agendamentoService.confirmacaoPorEmailHabilitada()
                ? CONFIRMACAO_EMAIL_ATIVA
                : CONFIRMACAO_EMAIL_INATIVA;
        String diasUteis = CABECALHO_DIAS_UTEIS + proximosDiasUteis(agora);
        return PROMPT_BASE + "\n\n" + confirmacaoEmail
                + "\n\n" + diasUteis
                + "\n\nSituação atual: " + situacao
                + " (America/Sao_Paulo). Data e hora atuais: "
                + agora.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                + " (" + nomeDiaSemana(agora.getDayOfWeek()) + ", America/Sao_Paulo).";
    }

    /**
     * Lista os próximos dias úteis a partir da abertura atual (ou da próxima,
     * quando a loja está fechada), com dia da semana e data em dois formatos.
     * Evita que o LLM calcule datas/dias da semana por conta própria.
     */
    private static String proximosDiasUteis(LocalDateTime agora) {
        LocalDate hoje = agora.toLocalDate();
        LocalDate data = HorarioComercial.estaAberto(agora)
                ? hoje
                : HorarioComercial.proximaAbertura(agora)
                        .map(reabertura -> reabertura.toLocalDate())
                        .orElse(hoje);
        List<String> dias = new ArrayList<>(DIAS_UTEIS_NO_PROMPT);
        while (dias.size() < DIAS_UTEIS_NO_PROMPT) {
            DayOfWeek diaSemana = data.getDayOfWeek();
            if (diaSemana != DayOfWeek.SATURDAY && diaSemana != DayOfWeek.SUNDAY) {
                String marcadorHoje = data.equals(hoje) ? " (hoje)" : "";
                dias.add("- " + nomeDiaSemana(diaSemana) + ", "
                        + data.format(FORMATO_DATA_DIA) + " (" + data + ")" + marcadorHoje);
            }
            data = data.plusDays(1);
        }
        return String.join("\n", dias);
    }

    private static String nomeDiaSemana(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "segunda-feira";
            case TUESDAY -> "terça-feira";
            case WEDNESDAY -> "quarta-feira";
            case THURSDAY -> "quinta-feira";
            case FRIDAY -> "sexta-feira";
            case SATURDAY -> "sábado";
            case SUNDAY -> "domingo";
        };
    }

    private static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %,.2f", valor);
    }
}
