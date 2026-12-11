package br.com.mdautoeletrica.testutil;

import br.com.mdautoeletrica.application.BaseConhecimentoRepository;
import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Base de conhecimento fake em memória para testes das camadas
 * {@code application} e {@code web}. A busca é uma correspondência simples por
 * termo (sem ranking), suficiente para verificar a integração com o RAG.
 */
public final class BaseConhecimentoRepositoryFake implements BaseConhecimentoRepository {

    private final Map<Long, DocumentoConhecimento> documentos = new LinkedHashMap<>();
    private long proximoId = 1;

    @Override
    public void salvar(DocumentoConhecimento documento) {
        Objects.requireNonNull(documento, "documento não pode ser nulo");
        long id = documento.id() == 0 ? proximoId : documento.id();
        documentos.put(id, new DocumentoConhecimento(
                id, documento.titulo(), documento.categoria(), documento.conteudo()));
        proximoId = Math.max(proximoId, id + 1);
    }

    @Override
    public List<DocumentoConhecimento> buscarRelevantes(String consulta, int limite) {
        if (consulta == null || consulta.isBlank() || limite <= 0) {
            return List.of();
        }
        List<String> termos = termos(consulta);
        if (termos.isEmpty()) {
            return List.of();
        }
        return documentos.values().stream()
                .filter(documento -> termos.stream()
                        .anyMatch(termo -> texto(documento).contains(termo)))
                .limit(limite)
                .toList();
    }

    @Override
    public long contarDocumentos() {
        return documentos.size();
    }

    /** Documentos salvos, na ordem de inserção. */
    public List<DocumentoConhecimento> documentos() {
        return List.copyOf(documentos.values());
    }

    private static List<String> termos(String consulta) {
        String normalizada = Normalizer.normalize(consulta.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        List<String> termos = new ArrayList<>();
        for (String termo : normalizada.split("[^a-z0-9]+")) {
            if (termo.length() >= 2) {
                termos.add(termo);
            }
        }
        return termos;
    }

    private static String texto(DocumentoConhecimento documento) {
        String texto = documento.titulo() + " " + documento.categoria() + " "
                + documento.conteudo();
        return Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }
}
