package br.labprog.fluxarte.sincronizacao;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

/**
 * Le o JSON devolvido pelo Guarnice/Uira. Devolve listas e mapas simples; quem usa
 * transforma isso nos tipos do Fluxarte. Cada obra volta como Map para podermos
 * guardar o registro original inteiro, sem perder campo.
 */
@Component
public class LeitorGuarnice {

    private static final TypeReference<List<Long>> LISTA_DE_IDS = new TypeReference<>() { };
    private static final TypeReference<List<Map<String, Object>>> LISTA_DE_OBRAS = new TypeReference<>() { };

    private final ObjectMapper mapper;

    public LeitorGuarnice(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** Le "[2389,2086,3337]". Qualquer coisa fora desse formato vira GuarniceException. */
    public List<Long> lerIds(String json) {
        return ler(json, LISTA_DE_IDS, "a lista de ids");
    }

    /** Le o array de obras devolvido pelo POST por-ids. */
    public List<Map<String, Object>> lerObras(String json) {
        return ler(json, LISTA_DE_OBRAS, "os dados das obras");
    }

    private <T> T ler(String json, TypeReference<T> tipo, String descricao) {
        if (json == null || json.isBlank()) {
            throw new GuarniceException("Resposta vazia do Guarnice ao ler " + descricao);
        }
        try {
            T resultado = mapper.readValue(json, tipo);
            if (resultado == null) {
                throw new GuarniceException("Resposta do Guarnice sem conteudo ao ler " + descricao);
            }
            return resultado;
        } catch (JacksonException e) {
            throw new GuarniceException("Resposta do Guarnice fora do formato esperado ao ler " + descricao, e);
        }
    }
}