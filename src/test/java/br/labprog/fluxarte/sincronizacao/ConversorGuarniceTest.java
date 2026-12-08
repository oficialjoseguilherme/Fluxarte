package br.labprog.fluxarte.sincronizacao;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConversorGuarniceTest {

    @Test
    void duracaoConverteMinutosESegundos() {
        assertThat(ConversorGuarnice.duracaoParaSegundos("07min")).isEqualTo(420);
        assertThat(ConversorGuarnice.duracaoParaSegundos("1min2s")).isEqualTo(62);
        assertThat(ConversorGuarnice.duracaoParaSegundos("1h20min")).isEqualTo(4800);
        assertThat(ConversorGuarnice.duracaoParaSegundos("45s")).isEqualTo(45);
    }

    @Test
    void duracaoVaziaOuInvalidaViraNull() {
        assertThat(ConversorGuarnice.duracaoParaSegundos("")).isNull();
        assertThat(ConversorGuarnice.duracaoParaSegundos(null)).isNull();
        assertThat(ConversorGuarnice.duracaoParaSegundos("N/A")).isNull();
        assertThat(ConversorGuarnice.duracaoParaSegundos("0min")).isNull();
        assertThat(ConversorGuarnice.duracaoParaSegundos("longo")).isNull();
    }

    @Test
    void classificacaoConverteAsSiglasDoUira() {
        assertThat(ConversorGuarnice.classificacao("AL")).contains(ClassificacaoIndicativa.LIVRE);
        assertThat(ConversorGuarnice.classificacao("A10")).contains(ClassificacaoIndicativa.DEZ);
        assertThat(ConversorGuarnice.classificacao("a14")).contains(ClassificacaoIndicativa.QUATORZE);
        assertThat(ConversorGuarnice.classificacao("A18")).contains(ClassificacaoIndicativa.DEZOITO);
    }

    @Test
    void classificacaoDesconhecidaVoltaVazia() {
        assertThat(ConversorGuarnice.classificacao("XX")).isEmpty();
        assertThat(ConversorGuarnice.classificacao("")).isEmpty();
        assertThat(ConversorGuarnice.classificacao(null)).isEmpty();
    }

    @Test
    void generoIgnoraAcentoEspacoEMaiuscula() {
        assertThat(ConversorGuarnice.genero("Ficção")).contains(NomeGenero.FICCAO);
        assertThat(ConversorGuarnice.genero("Animação ")).contains(NomeGenero.ANIMACAO);
        assertThat(ConversorGuarnice.genero("DOCUMENTARIO")).contains(NomeGenero.DOCUMENTARIO);
        assertThat(ConversorGuarnice.genero("Gênero inexistente")).isEmpty();
        assertThat(ConversorGuarnice.genero("")).isEmpty();
    }

    @Test
    void embedAceitaPlayerDoGuarniceEAsFormasDoEduplay() {
        String esperado = "https://eduplay.rnp.br/app/video/embed/265078";
        assertThat(ConversorGuarnice.embedEduplay("https://dados-guarnice.ufma.br/public/player?videoId=265078"))
                .contains(esperado);
        assertThat(ConversorGuarnice.embedEduplay("https://eduplay.rnp.br/portal/video/embed/265078"))
                .contains(esperado);
        assertThat(ConversorGuarnice.embedEduplay("https://eduplay.rnp.br/app/video/265078"))
                .contains(esperado);
    }

    @Test
    void embedRejeitaLinkSemIdOuVazio() {
        assertThat(ConversorGuarnice.embedEduplay("https://exemplo.com/video")).isEmpty();
        assertThat(ConversorGuarnice.embedEduplay("https://dados-guarnice.ufma.br/public/player")).isEmpty();
        assertThat(ConversorGuarnice.embedEduplay("")).isEmpty();
        assertThat(ConversorGuarnice.embedEduplay(null)).isEmpty();
        assertThat(ConversorGuarnice.embedEduplay("nao e url")).isEmpty();
    }

    @Test
    void tagsViramListaSemItensVazios() {
        assertThat(ConversorGuarnice.tags("lanchonete, cigarro, relacionamento, ódio, amor "))
                .containsExactly("lanchonete", "cigarro", "relacionamento", "ódio", "amor");
        assertThat(ConversorGuarnice.tags("a,, b ,")).containsExactly("a", "b");
        assertThat(ConversorGuarnice.tags("")).isEmpty();
        assertThat(ConversorGuarnice.tags(null)).isEmpty();
    }

    @Test
    void valorOuNullTrataBrancoENaoSeAplica() {
        assertThat(ConversorGuarnice.valorOuNull("  ")).isNull();
        assertThat(ConversorGuarnice.valorOuNull("n/a")).isNull();
        assertThat(ConversorGuarnice.valorOuNull(" Gustavo ")).isEqualTo("Gustavo");
    }
}