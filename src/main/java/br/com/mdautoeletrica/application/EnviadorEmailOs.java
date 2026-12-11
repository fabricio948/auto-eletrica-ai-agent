package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.Cliente;
import br.com.mdautoeletrica.domain.OrdemServico;

/**
 * Porta de envio do e-mail de confirmação da Ordem de Serviço.
 * Desacoplada de Spring e de detalhes de SMTP: a infraestrutura decide como
 * entregar a mensagem e quando o envio está configurado.
 */
public interface EnviadorEmailOs {

    /**
     * Envia a confirmação de abertura da OS para o e-mail do cliente.
     * O caso de uso chama este método apenas quando {@link #habilitado()} for
     * {@code true} e trata qualquer falha sem desfazer a Ordem de Serviço.
     */
    void enviarConfirmacao(Cliente cliente, OrdemServico ordemServico);

    /** Indica se há configuração suficiente para o envio acontecer. */
    default boolean habilitado() {
        return true;
    }
}
