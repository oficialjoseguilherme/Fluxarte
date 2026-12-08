package br.labprog.fluxarte.sincronizacao;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeitorGuarniceTest {

    // Registro adaptado de uma obra real do Uira (sinopse encurtada)
    private static final String OBRA_PRIMAVERA = """
            [{"id":2758,"titulo":"Primavera (SP)","sinopse":"A primavera traz coisas boas.",
              "tags":"amigos, animação, inimigos, ódio, amor","ano":1993,"classificacaoIndicativa":"A10",
              "genero":"Animação ","duracao":"1min2s","uf":"SP",
              "linkVideoFilme":"https://dados-guarnice.ufma.br/public/player?videoId=262532",
              "linkVideoDirecao":null,"edicao":"N/A","miniBioDiretor":"",
              "statusPublicacao":"PUBLICO","posicao":19,"exibirEmCinemateca":true,
              "categorias":[{"id":175,"titulo":"MOSTRA COMPETITIVA DE VÍDEO",
                "evento":{"id":17,"ano":1994,"statusPublicacao":"PUBLICO"},
                "competitiva":true,"paralela":false,"posicao":2}],
              "sessoes":[]}]
            """;

    private final LeitorGuarnice leitor = new LeitorGuarnice(JsonMapper.builder().build());

    @Test
    void leListaDeIds() {
        assertThat(leitor.lerIds("[2389,2086,3337]")).containsExactly(2389L, 2086L, 3337L);
    }

    @Test
    void leListaDeIdsVazia() {
        assertThat(leitor.lerIds("[]")).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void leObraPreservandoCamposAcentosENulos() {
        List<Map<String, Object>> obras = leitor.lerObras(OBRA_PRIMAVERA);

        assertThat(obras).hasSize(1);
        Map<String, Object> obra = obras.get(0);
        assertThat(((Number) obra.get("id")).longValue()).isEqualTo(2758L);
        assertThat(obra.get("titulo")).isEqualTo("Primavera (SP)");
        assertThat(obra.get("tags")).isEqualTo("amigos, animação, inimigos, ódio, amor");
        assertThat(obra.get("genero")).isEqualTo("Animação ");
        assertThat(obra.get("miniBioDiretor")).isEqualTo("");
        assertThat(obra).containsKey("linkVideoDirecao");
        assertThat(obra.get("linkVideoDirecao")).isNull();
        assertThat(obra.get("exibirEmCinemateca")).isEqualTo(true);
        assertThat((List<Object>) obra.get("sessoes")).isEmpty();

        List<Map<String, Object>> categorias = (List<Map<String, Object>>) obra.get("categorias");
        assertThat(categorias).hasSize(1);
        Map<String, Object> evento = (Map<String, Object>) categorias.get(0).get("evento");
        assertThat(((Number) evento.get("ano")).intValue()).isEqualTo(1994);
    }

    @Test
    void jsonInvalidoOuVazioViraGuarniceException() {
        assertThatThrownBy(() -> leitor.lerIds("isto nao e json"))
                .isInstanceOf(GuarniceException.class);
        assertThatThrownBy(() -> leitor.lerIds(""))
                .isInstanceOf(GuarniceException.class);
        assertThatThrownBy(() -> leitor.lerIds(null))
                .isInstanceOf(GuarniceException.class);
        assertThatThrownBy(() -> leitor.lerObras("{\"erro\":\"fora do formato\"}"))
                .isInstanceOf(GuarniceException.class);
    }
}