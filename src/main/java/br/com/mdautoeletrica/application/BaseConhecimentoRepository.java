package br.com.mdautoeletrica.application;

import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.util.List;

/**
 * Porta de acesso à base de conhecimento da MD Auto Elétrica, independente de
 * banco de dados ou framework. A implementação concreta fica na camada
 * {@code infrastructure}.
 */
public interface BaseConhecimentoRepository {

    /**
     * Persiste um documento da base de conhecimento.
     *
     * @param documento documento a salvar; quando {@code id} é {@code 0}, a
     *                  implementação gera o identificador
     */
    void salvar(DocumentoConhecimento documento);

    /**
     * Recupera os documentos mais relevantes para uma consulta textual.
     *
     * @param consulta texto de consulta do cliente (pode conter caracteres especiais)
     * @param limite   quantidade máxima de documentos retornados
     * @return documentos ordenados do mais para o menos relevante; vazio quando
     *         não há correspondência ou a consulta não tem termos válidos
     */
    List<DocumentoConhecimento> buscarRelevantes(String consulta, int limite);

    /** Quantidade de documentos cadastrados na base de conhecimento. */
    long contarDocumentos();
}
