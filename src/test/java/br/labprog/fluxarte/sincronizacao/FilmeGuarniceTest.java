package br.labprog.fluxarte.sincronizacao;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilmeGuarniceTest {

    // Registro adaptado da obra real 3149 (sinopse encurtada)
    private static final String OBRA_3149 = """
            {"id":3149,"titulo":"Trilogia do amor – Parte 1 (RS)",
             "sinopse":"O que os olhos não veem o coração não ouve.\\r\\n",
             "tags":"lanchonete, cigarro, relacionamento, ódio, amor ","ano":2001,
             "classificacaoIndicativa":"AL","genero":"Ficção","duracao":"07min","uf":"RS",
             "linkVideoFilme":"https://dados-guarnice.ufma.br/public/player?videoId=265078",
             "linkVideoDirecao":null,"linkVideoTrailer":null,
             "imagemFile":"img-e301db361042d2940227b0655e605073-202506155100806.jpg",
             "direcao":"Gustavo Spolidoro","edicao":"N/A","elenco":"N/A","miniBioDiretor":"",
             "statusPublicacao":"PUBLICO","posicao":24,"exibirEmCinemateca":true,
             "categorias":[{"id":252,"titulo":"CONCURSO GUARNICÊ DE VÍDEO","statusPublicacao":"PUBLICO",
               "evento":{"id":25,"ano":2002,"statusPublicacao":"PUBLICO"},
               "competitiva":true,"paralela":false}],
             "sessoes":[]}
            """;

    private static Map<String, Object> mapa(String json) {
        return JsonMapper.builder().build().readValue(json, new TypeReference<Map<String, Object>>() { });
    }

    @Test
    void converteObraReal() {
        FilmeGuarnice filme = FilmeGuarnice.de(mapa(OBRA_3149));

        assertThat(filme.idExterno()).isEqualTo(3149L);
        assertThat(filme.titulo()).isEqualTo("Trilogia do amor – Parte 1 (RS)");
        assertThat(filme.anoProducao()).isEqualTo(2001);
        assertThat(filme.diretor()).isEqualTo("Gustavo Spolidoro");
        assertThat(filme.estadoOrigem()).isEqualTo("RS");
        assertThat(filme.duracaoSegundos()).isEqualTo(420);
        assertThat(filme.classificacao()).isEqualTo(ClassificacaoIndicativa.LIVRE);
        assertThat(filme.genero()).isEqualTo(NomeGenero.FICCAO);
        assertThat(filme.tags()).containsExactly("lanchonete", "cigarro", "relacionamento", "ódio", "amor");
        assertThat(filme.embedFilme()).isEqualTo("https://eduplay.rnp.br/app/video/embed/265078");
        assertThat(filme.embedTrailer()).isNull();
        assertThat(filme.embedDirecao()).isNull();
        assertThat(filme.arquivoImagem()).startsWith("img-e301db36");
        assertThat(filme.publico()).isTrue();
        assertThat(filme.exibirEmCinemateca()).isTrue();
        assertThat(filme.registroOriginal()).containsKey("elenco");
        assertThat(filme.posicao()).isEqualTo(24);
        assertThat(filme.statusPublicacao()).isEqualTo("PUBLICO");
        assertThat(filme.linkVotacao()).isNull();
    }

    @Test
    void fichaTecnicaTemSoOQueNaoEVazioNemNA() {
        FilmeGuarnice filme = FilmeGuarnice.de(mapa("""
                {"id":3149,"titulo":"X","roteiro":"Gustavo Spolidoro, Julio Andrade","fotografia":"Claudio Zigiotto",
                 "edicao":"N/A","arte":"N/A","trilha":"","elenco":null,"produtora":"N/A",
                 "complementoFichaTecnica":"N/A","direcao":"Gustavo Spolidoro"}
                """));

        assertThat(filme.fichaTecnica()).hasSize(2);
        assertThat(filme.fichaTecnica()).containsEntry("roteiro", "Gustavo Spolidoro, Julio Andrade");
        assertThat(filme.fichaTecnica()).containsEntry("fotografia", "Claudio Zigiotto");
    }

    @Test
    void convertesSessoesComJanelaDeDatas() {
        FilmeGuarnice filme = FilmeGuarnice.de(mapa("""
                {"id":2510,"titulo":"X","sessoes":[{"id":162,"titulo":"sessao do primeiro dia",
                  "evento":{"id":3,"statusPublicacao":"PRIVADO"},"statusPublicacao":"PUBLICO",
                  "inicio":"2026-08-20T00:00:00","fim":"2026-08-20T23:59:00","dentroHorarioExibicao":false},
                 {"id":163,"titulo":"sem evento"}]}
                """));

        assertThat(filme.sessoes()).hasSize(1);
        FilmeGuarnice.SessaoGuarnice sessao = filme.sessoes().get(0);
        assertThat(sessao.id()).isEqualTo(162L);
        assertThat(sessao.eventoId()).isEqualTo(3L);
        assertThat(sessao.inicio().getDayOfMonth()).isEqualTo(20);
        assertThat(sessao.fim().getMinute()).isEqualTo(59);
        assertThat(sessao.dentroHorario()).isFalse();
    }

    @Test
    void convertesCategoriasComEvento() {
        FilmeGuarnice filme = FilmeGuarnice.de(mapa(OBRA_3149));

        assertThat(filme.categorias()).hasSize(1);
        FilmeGuarnice.CategoriaGuarnice categoria = filme.categorias().get(0);
        assertThat(categoria.eventoId()).isEqualTo(25L);
        assertThat(categoria.eventoAno()).isEqualTo(2002);
        assertThat(categoria.titulo()).isEqualTo("CONCURSO GUARNICÊ DE VÍDEO");
        assertThat(categoria.competitiva()).isTrue();
        assertThat(categoria.paralela()).isFalse();
        assertThat(categoria.id()).isEqualTo(252L);
        assertThat(categoria.statusPublicacao()).isEqualTo("PUBLICO");
        assertThat(categoria.descricao()).isNull();
        assertThat(categoria.tags()).isNull();
    }

    @Test
    void camposVaziosOuDesconhecidosViramNull() {
        FilmeGuarnice filme = FilmeGuarnice.de(mapa("""
                {"id":1,"titulo":"X","sinopse":"","classificacaoIndicativa":"ZZ","genero":"Outro",
                 "duracao":"N/A","uf":"","linkVideoFilme":"https://exemplo.com/video.mp4",
                 "statusPublicacao":"RASCUNHO","exibirEmCinemateca":false}
                """));

        assertThat(filme.sinopse()).isNull();
        assertThat(filme.classificacao()).isNull();
        assertThat(filme.genero()).isNull();
        assertThat(filme.duracaoSegundos()).isNull();
        assertThat(filme.estadoOrigem()).isNull();
        assertThat(filme.embedFilme()).isNull();
        assertThat(filme.publico()).isFalse();
        assertThat(filme.exibirEmCinemateca()).isFalse();
        assertThat(filme.categorias()).isEmpty();
        assertThat(filme.tags()).isEqualTo(List.of());
    }

    @Test
    void semIdOuTituloLancaExcecao() {
        assertThatThrownBy(() -> FilmeGuarnice.de(mapa("{\"titulo\":\"X\"}")))
                .isInstanceOf(GuarniceException.class);
        assertThatThrownBy(() -> FilmeGuarnice.de(mapa("{\"id\":1,\"titulo\":\"  \"}")))
                .isInstanceOf(GuarniceException.class);
        assertThatThrownBy(() -> FilmeGuarnice.de(null))
                .isInstanceOf(GuarniceException.class);
    }
}