package br.com.mdautoeletrica.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Ordem de Serviço da MD Auto Elétrica.
 * Imutável; valida campos obrigatórios, o horário comercial do agendamento e
 * a compatibilidade entre o tipo de serviço e a taxa de socorro do orçamento.
 */
public record OrdemServico(
        String id,
        long clienteId,
        String clienteNome,
        String clienteContato,
        String veiculo,
        String descricaoServico,
        TipoServico tipoServico,
        FormaPagamento formaPagamento,
        Orcamento orcamento,
        LocalDateTime agendadoPara,
        StatusOrdemServico status,
        EnderecoAtendimento enderecoAtendimento) {

    /** Mantém compatibilidade para OS sem endereço (atendimentos de oficina). */
    public OrdemServico(String id, long clienteId, String clienteNome, String clienteContato,
                        String veiculo, String descricaoServico, TipoServico tipoServico,
                        FormaPagamento formaPagamento, Orcamento orcamento,
                        LocalDateTime agendadoPara, StatusOrdemServico status) {
        this(id, clienteId, clienteNome, clienteContato, veiculo, descricaoServico,
                tipoServico, formaPagamento, orcamento, agendadoPara, status, null);
    }

    public OrdemServico {
        id = exigirTexto(id, "id");
        if (clienteId < 0) {
            throw new IllegalArgumentException("clienteId não pode ser negativo: " + clienteId);
        }
        clienteNome = exigirTexto(clienteNome, "clienteNome");
        clienteContato = exigirTexto(clienteContato, "clienteContato");
        veiculo = exigirTexto(veiculo, "veiculo");
        descricaoServico = exigirTexto(descricaoServico, "descricaoServico");
        tipoServico = Objects.requireNonNull(tipoServico, "tipoServico não pode ser nulo");
        formaPagamento = Objects.requireNonNull(formaPagamento, "formaPagamento não pode ser nulo");
        orcamento = Objects.requireNonNull(orcamento, "orcamento não pode ser nulo");
        Objects.requireNonNull(agendadoPara, "agendadoPara não pode ser nulo");
        status = Objects.requireNonNull(status, "status não pode ser nulo");

        if (tipoServico.cobraTaxaSocorro()) {
            if (enderecoAtendimento == null) {
                throw new IllegalArgumentException(
                        "endereço de atendimento é obrigatório para socorro (rua, número e CEP)");
            }
        } else {
            enderecoAtendimento = null;
        }

        if (!HorarioComercial.estaAberto(agendadoPara)) {
            throw new IllegalArgumentException(
                    "agendamento deve estar dentro do horário comercial: " + agendadoPara);
        }

        BigDecimal taxaEsperada = tipoServico.cobraTaxaSocorro()
                ? Orcamento.TAXA_SOCORRO
                : BigDecimal.ZERO;
        if (orcamento.taxaSocorro().compareTo(taxaEsperada) != 0) {
            throw new IllegalArgumentException("taxa de socorro " + orcamento.taxaSocorro()
                    + " é incompatível com o tipo de serviço " + tipoServico);
        }
        if (orcamento.acrescimoParafusoSuporte() && !tipoServico.cobraTaxaSocorro()) {
            throw new IllegalArgumentException(
                    "acréscimo de parafuso/suporte só se aplica a atendimentos de socorro");
        }
    }

    public boolean temEnderecoAtendimento() {
        return enderecoAtendimento != null;
    }

    private static String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ser vazio");
        }
        return valor.trim();
    }
}
