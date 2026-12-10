package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.util.List;
import java.util.Objects;

/**
 * Caso de uso de consulta à base de conhecimento (RAG), usado pelo CLI para
 * diagnóstico e por fluxos que precisam recuperar trechos relevantes.
 */
public final class ConsultaBaseConhecimentoService {

    /** Quantidade padrão de documentos recuperados em uma consulta. */
    public static final int LIMITE_PADRAO = 5;

    private final BaseConhecimentoRepository repositorio;

    public ConsultaBaseConhecimentoService(BaseConhecimentoRepository repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
    }

    /** Busca os documentos mais relevantes usando o limite padrão. */
    public List<DocumentoConhecimento> buscarRelevantes(String consulta) {
        return buscarRelevantes(consulta, LIMITE_PADRAO);
    }

    /**
     * Busca os documentos mais relevantes para a consulta.
     *
     * @param consulta texto de consulta
     * @param limite   quantidade máxima de documentos
     * @return documentos relevantes, possivelmente vazio
     * @throws IllegalArgumentException se o limite não for positivo
     */
    public List<DocumentoConhecimento> buscarRelevantes(String consulta, int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("limite deve ser positivo: " + limite);
        }
        return repositorio.buscarRelevantes(consulta, limite);
    }

    /** Quantidade de documentos cadastrados. */
    public long contarDocumentos() {
        return repositorio.contarDocumentos();
    }
}
