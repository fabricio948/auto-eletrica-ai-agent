package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.EnviadorEmailOs;
import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.OrdemServico;
import java.util.ArrayList;
import java.util.List;

/**
 * Enviador de e-mail em memória para testes: registra as confirmações,
 * permite simular envio desabilitado ou falha.
 */
public final class EnviadorEmailOsFake implements EnviadorEmailOs {

    public record Confirmacao(Cliente cliente, OrdemServico ordemServico) {
    }

    private final boolean habilitado;
    private final RuntimeException falha;
    private final List<Confirmacao> enviadas = new ArrayList<>();

    public EnviadorEmailOsFake() {
        this(true, null);
    }

    private EnviadorEmailOsFake(boolean habilitado, RuntimeException falha) {
        this.habilitado = habilitado;
        this.falha = falha;
    }

    public static EnviadorEmailOsFake ativo() {
        return new EnviadorEmailOsFake();
    }

    public static EnviadorEmailOsFake desabilitado() {
        return new EnviadorEmailOsFake(false, null);
    }

    public static EnviadorEmailOsFake comFalha() {
        return new EnviadorEmailOsFake(true, new IllegalStateException("SMTP indisponível"));
    }

    @Override
    public boolean habilitado() {
        return habilitado;
    }

    @Override
    public void enviarConfirmacao(Cliente cliente, OrdemServico ordemServico) {
        if (falha != null) {
            throw falha;
        }
        enviadas.add(new Confirmacao(cliente, ordemServico));
    }

    public List<Confirmacao> enviadas() {
        return List.copyOf(enviadas);
    }
}
