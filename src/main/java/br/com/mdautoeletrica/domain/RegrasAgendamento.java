package br.com.mdautoeletrica.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Regras determinísticas de agendamento da MD Auto Elétrica, aplicadas antes
 * de persistir uma nova Ordem de Serviço.
 *
 * <p>A consulta de agenda considera apenas as OS ativas
 * ({@link StatusOrdemServico#estaAtiva()}) e devolve um resultado explícito:
 * disponível ou o motivo da indisponibilidade. Agendamentos no <strong>mesmo
 * horário</strong> não são barrados pelo intervalo de segurança: eles são
 * limitados pela capacidade de {@value #CAPACIDADE_MAXIMA_POR_HORARIO} carros
 * por horário. O intervalo de {@value #INTERVALO_SEGURANCA_HORAS} horas vale
 * entre horários distintos, o que na prática restringe cada janela de 3 horas
 * a um único horário.</p>
 */
public final class RegrasAgendamento {

    /** Máximo de OS ativas por cliente (uma por veículo ativo). */
    public static final int MAX_OS_ATIVAS_POR_CLIENTE = 2;

    /** Capacidade máxima de carros para um mesmo horário. */
    public static final int CAPACIDADE_MAXIMA_POR_HORARIO = 4;

    /** Intervalo mínimo entre agendamentos ativos em horários distintos. */
    public static final int INTERVALO_SEGURANCA_HORAS = 3;

    private static final Duration INTERVALO_SEGURANCA = Duration.ofHours(INTERVALO_SEGURANCA_HORAS);
    private static final String MENSAGEM_FORA_DO_HORARIO =
            "agendamento deve estar dentro do horário comercial: ";
    private static final String MENSAGEM_CAPACIDADE = "capacidade máxima de "
            + CAPACIDADE_MAXIMA_POR_HORARIO + " carros para este horário atingida; "
            + "escolha outro horário ou fale com a equipe";
    private static final String MENSAGEM_INTERVALO = "é necessário intervalo mínimo de "
            + INTERVALO_SEGURANCA_HORAS + " horas entre agendamentos ativos; "
            + "escolha outro horário";

    private RegrasAgendamento() {
    }

    /**
     * Verifica deterministicamente se o horário pode receber um novo
     * agendamento, sem considerar limites por cliente.
     *
     * @param horario    horário desejado
     * @param existentes OS já cadastradas (ativas e inativas)
     * @return disponibilidade explícita; quando indisponível, com o motivo
     */
    public static DisponibilidadeAgenda verificarDisponibilidade(LocalDateTime horario,
                                                                 List<OrdemServico> existentes) {
        Objects.requireNonNull(horario, "horario não pode ser nulo");
        Objects.requireNonNull(existentes, "existentes não podem ser nulos");

        if (!HorarioComercial.estaAberto(horario)) {
            return DisponibilidadeAgenda.indisponivel(MENSAGEM_FORA_DO_HORARIO + horario);
        }

        List<OrdemServico> ativas = ativas(existentes);
        if (capacidadeAtingida(horario, ativas)) {
            return DisponibilidadeAgenda.indisponivel(MENSAGEM_CAPACIDADE);
        }
        if (intervaloInsuficiente(horario, ativas)) {
            return DisponibilidadeAgenda.indisponivel(MENSAGEM_INTERVALO);
        }
        return DisponibilidadeAgenda.disponivel();
    }

    /**
     * Valida uma tentativa de agendamento contra as OS ativas já existentes.
     *
     * @param clienteId  identificador do cliente
     * @param veiculo    veículo do agendamento (modelo/ano)
     * @param horario    horário desejado
     * @param existentes OS já cadastradas (ativas e inativas)
     * @throws IllegalArgumentException com o motivo da recusa
     */
    public static void validar(long clienteId, String veiculo, LocalDateTime horario,
                               List<OrdemServico> existentes) {
        if (clienteId < 0) {
            throw new IllegalArgumentException("clienteId não pode ser negativo: " + clienteId);
        }
        Objects.requireNonNull(veiculo, "veiculo não pode ser nulo");
        Objects.requireNonNull(horario, "horario não pode ser nulo");
        Objects.requireNonNull(existentes, "existentes não podem ser nulos");

        Optional<String> indisponibilidade =
                verificarDisponibilidade(horario, existentes).motivo();
        if (indisponibilidade.isPresent()) {
            throw new IllegalArgumentException(indisponibilidade.get());
        }

        List<OrdemServico> ativas = ativas(existentes);
        validarDuplicidade(clienteId, veiculo, ativas);
        validarLimitePorCliente(clienteId, ativas);
    }

    private static List<OrdemServico> ativas(List<OrdemServico> existentes) {
        return existentes.stream()
                .filter(ordemServico -> ordemServico.status().estaAtiva())
                .toList();
    }

    private static boolean capacidadeAtingida(LocalDateTime horario,
                                              List<OrdemServico> ativas) {
        long noHorario = ativas.stream()
                .filter(ordemServico -> ordemServico.agendadoPara().equals(horario))
                .count();
        return noHorario >= CAPACIDADE_MAXIMA_POR_HORARIO;
    }

    private static boolean intervaloInsuficiente(LocalDateTime horario,
                                                 List<OrdemServico> ativas) {
        long minutos = INTERVALO_SEGURANCA.toMinutes();
        return ativas.stream()
                .map(ordemServico -> ordemServico.agendadoPara())
                .filter(outro -> !outro.equals(horario))
                .anyMatch(outro -> Math.abs(Duration.between(horario, outro).toMinutes()) < minutos);
    }

    private static void validarDuplicidade(long clienteId, String veiculo,
                                           List<OrdemServico> ativas) {
        boolean duplicada = ativas.stream().anyMatch(ordemServico ->
                ordemServico.clienteId() == clienteId
                        && ordemServico.veiculo().strip().equalsIgnoreCase(veiculo.strip()));
        if (duplicada) {
            throw new IllegalArgumentException(
                    "já existe uma OS ativa para este cliente e veículo; "
                            + "informe outro veículo ou aguarde a conclusão");
        }
    }

    private static void validarLimitePorCliente(long clienteId, List<OrdemServico> ativas) {
        long ativasDoCliente = ativas.stream()
                .filter(ordemServico -> ordemServico.clienteId() == clienteId)
                .count();
        if (ativasDoCliente >= MAX_OS_ATIVAS_POR_CLIENTE) {
            throw new IllegalArgumentException("limite de " + MAX_OS_ATIVAS_POR_CLIENTE
                    + " OS ativas por cliente atingido; "
                    + "conclua uma OS ou fale com a equipe");
        }
    }
}
