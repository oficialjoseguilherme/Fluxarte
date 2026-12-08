package br.labprog.fluxarte.sincronizacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UrlsGuarniceTest {

    @Test
    void montaUrlDaImagemNoPadraoDasObrasExistentes() {
        assertThat(UrlsGuarnice.imagem(UrlsGuarnice.MODELO_IMAGEM_PADRAO, "img-e301db36-2025.jpg"))
                .isEqualTo("https://dados-guarnice.ufma.br/api/imagens/arquivo/img-e301db36-2025.jpg?altura=190");
    }

    @Test
    void semArquivoNaoHaUrl() {
        assertThat(UrlsGuarnice.imagem(UrlsGuarnice.MODELO_IMAGEM_PADRAO, null)).isNull();
        assertThat(UrlsGuarnice.imagem(UrlsGuarnice.MODELO_IMAGEM_PADRAO, "  ")).isNull();
    }

    @Test
    void modeloPodeApontarParaOutroArmazenamento() {
        assertThat(UrlsGuarnice.imagem("https://cdn.exemplo.com/posters/{arquivo}", "a.jpg"))
                .isEqualTo("https://cdn.exemplo.com/posters/a.jpg");
    }

    @Test
    void montaUrlDeDetalhesNoUira() {
        assertThat(UrlsGuarnice.detalhes(3149L)).isEqualTo("https://uira.ufma.br/filme?idFilme=3149&cinemateca=true");
    }
}