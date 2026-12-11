package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.EnderecoAtendimento;
import br.com.mdautoeletrica.domain.FormaPagamento;
import br.com.mdautoeletrica.domain.TipoServico;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrai a intenção estruturada de abertura de OS do texto retornado pelo LLM.
 * O protocolo é um bloco delimitado por {@code [ABRIR_OS]}...{@code [/ABRIR_OS]}
 * contendo um JSON com os dados do agendamento. O parsing é determinístico;
 * campos ausentes ou inválidos geram {@link IllegalArgumentException} com
 * mensagem legível.
 */
public final class ExtratorIntencaoAberturaOs {

    /**
     * Aceita caracteres extras (aspas/espaços) antes do {@code ]} de fechamento,
     * como em {@code [/ABRIR_OS"]}, sem exigir que o LLM acerte o delimitador
     * exato.
     */
    private static final Pattern BLOCO = Pattern.compile(
            "\\[ABRIR_OS\\](.*?)\\[/ABRIR_OS[\"'\\s]*\\]", Pattern.DOTALL);

    private final ObjectMapper objectMapper;

    public ExtratorIntencaoAberturaOs() {
        this(new ObjectMapper());
    }

    ExtratorIntencaoAberturaOs(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper não pode ser nulo");
    }

    /**
     * Retorna os dados de agendamento quando o bloco de intenção estiver
     * presente e válido; vazio quando o LLM não sinalizou abertura de OS.
     *
     * @throws IllegalArgumentException quando o bloco existe mas está inválido
     */
    public Optional<DadosAgendamento> extrair(String respostaLlm) {
        return extrair(respostaLlm, null);
    }

    /**
     * Variante usada quando o canal já conhece o telefone do cliente (ex.:
     * WhatsApp): preenche {@code clienteTelefone} quando o LLM o omite.
     */
    public Optional<DadosAgendamento> extrair(String respostaLlm, String telefonePadrao) {
        Objects.requireNonNull(respostaLlm, "respostaLlm não pode ser nula");
        Matcher matcher = BLOCO.matcher(respostaLlm);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(interpretar(matcher.group(1), telefonePadrao));
    }

    /** Remove o bloco de intenção do texto exibido ao cliente. */
    public String removerBloco(String respostaLlm) {
        Objects.requireNonNull(respostaLlm, "respostaLlm não pode ser nula");
        return BLOCO.matcher(respostaLlm).replaceAll("").strip();
    }

    private DadosAgendamento interpretar(String json, String telefonePadrao) {
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("dados de agendamento inválidos");
            }
            return new DadosAgendamento(
                    textoObrigatorio(node, "clienteNome"),
                    telefoneOpcionalOuPadrao(node, "clienteTelefone", telefonePadrao),
                    textoObrigatorio(node, "clienteEmail"),
                    textoObrigatorio(node, "veiculo"),
                    textoObrigatorio(node, "descricaoServico"),
                    enumObrigatorio(node, "tipoServico", TipoServico.class),
                    enumObrigatorio(node, "formaPagamento", FormaPagamento.class),
                    decimalObrigatorio(node, "valorPix"),
                    decimalObrigatorio(node, "valorCartao"),
                    dataHoraObrigatoria(node, "agendadoPara"),
                    booleanoOpcional(node, "acrescimoParafusoSuporte"),
                    enderecoOpcional(node, "enderecoAtendimento"));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("dados de agendamento inválidos: JSON malformado", e);
        }
    }

    private static String textoObrigatorio(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        if (valor == null || !valor.isTextual() || valor.asText().isBlank()) {
            throw new IllegalArgumentException("campo '" + campo + "' ausente ou vazio");
        }
        return valor.asText().trim();
    }

    private static <E extends Enum<E>> E enumObrigatorio(JsonNode node, String campo, Class<E> tipo) {
        String valor = textoObrigatorio(node, campo);
        try {
            return Enum.valueOf(tipo, valor.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("campo '" + campo + "' inválido: " + valor, e);
        }
    }

    private static BigDecimal decimalObrigatorio(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        if (valor == null) {
            throw new IllegalArgumentException("campo '" + campo + "' ausente");
        }
        if (valor.isNumber()) {
            return valor.decimalValue();
        }
        if (valor.isTextual() && !valor.asText().isBlank()) {
            try {
                return new BigDecimal(valor.asText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("campo '" + campo + "' inválido: " + valor.asText(), e);
            }
        }
        throw new IllegalArgumentException("campo '" + campo + "' inválido");
    }

    private static EnderecoAtendimento enderecoOpcional(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        if (valor == null || valor.isNull()) {
            return null;
        }
        if (!valor.isObject()) {
            throw new IllegalArgumentException("campo '" + campo + "' deve ser um objeto");
        }
        return new EnderecoAtendimento(
                textoObrigatorio(valor, "rua"),
                textoObrigatorio(valor, "numero"),
                textoObrigatorio(valor, "cep"),
                textoOpcional(valor, "pontoReferencia"));
    }

    private static String telefoneOpcionalOuPadrao(JsonNode node, String campo,
                                                    String telefonePadrao) {
        JsonNode valor = node.get(campo);
        if (valor != null && valor.isTextual() && !valor.asText().isBlank()) {
            return valor.asText().strip();
        }
        if (telefonePadrao != null && !telefonePadrao.isBlank()) {
            return telefonePadrao.strip();
        }
        throw new IllegalArgumentException("campo '" + campo + "' ausente ou vazio");
    }

    private static String textoOpcional(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        if (valor == null || valor.isNull()) {
            return null;
        }
        if (!valor.isTextual()) {
            throw new IllegalArgumentException("campo '" + campo + "' deve ser texto");
        }
        return valor.asText().strip();
    }

    private static boolean booleanoOpcional(JsonNode node, String campo) {
        JsonNode valor = node.get(campo);
        if (valor == null || valor.isNull()) {
            return false;
        }
        if (!valor.isBoolean()) {
            throw new IllegalArgumentException("campo '" + campo + "' deve ser booleano");
        }
        return valor.asBoolean();
    }

    private static LocalDateTime dataHoraObrigatoria(JsonNode node, String campo) {
        String valor = textoObrigatorio(node, campo);
        try {
            return LocalDateTime.parse(valor);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "campo '" + campo + "' deve usar o formato AAAA-MM-DDTHH:MM", e);
        }
    }
}
