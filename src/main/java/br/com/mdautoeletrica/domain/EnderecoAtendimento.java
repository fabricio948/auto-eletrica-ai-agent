package br.com.mdautoeletrica.domain;

/**
 * Endereço de atendimento no local do cliente, obrigatório em atendimentos de
 * socorro. Rua, número e CEP são obrigatórios; o ponto de referência é
 * opcional.
 */
public record EnderecoAtendimento(String rua, String numero, String cep,
                                  String pontoReferencia) {

    public EnderecoAtendimento {
        rua = exigirTexto(rua, "rua");
        numero = exigirTexto(numero, "numero");
        cep = exigirTexto(cep, "cep");
        pontoReferencia = normalizarOpcional(pontoReferencia);
    }

    /** Representação legível usada no e-mail de confirmação e no comando /os. */
    public String resumo() {
        String base = rua + ", " + numero + " - CEP " + cep;
        return pontoReferencia == null
                ? base
                : base + " (referência: " + pontoReferencia + ")";
    }

    private static String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " não pode ser vazio");
        }
        return valor.strip();
    }

    private static String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }
}
