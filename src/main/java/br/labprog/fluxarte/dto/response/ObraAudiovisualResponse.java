package br.labprog.fluxarte.dto.response;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record ObraAudiovisualResponse(
    Long id,
    String titulo,
    String tituloOriginal,
    String diretor,
    String sinopse,
    Integer anoProducao,
    String idiomaOriginal,
    String posterUrl,
    String bannerUrl,
    String detalhesUrl,
    LocalDateTime dataInicioExibicao,
    LocalDateTime dataFimExibicao,
    ClassificacaoIndicativa classificacaoIndicativa,
    Set<NomeGenero> generos,
    Boolean exibivel,
    @JsonInclude(JsonInclude.Include.NON_NULL) CinematecaResponse cinemateca,
    BigDecimal mediaAvaliacoes,
    Long totalAvaliacoes,
    StatusAprovacao statusAprovacao,
    LocalDateTime dataEntradaCatalogo
) {
    public ObraAudiovisualResponse(
            Long id,
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            String detalhesUrl,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos,
            Boolean exibivel,
            CinematecaResponse cinemateca) {
        this(id, titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, detalhesUrl, dataInicioExibicao, dataFimExibicao,
                classificacaoIndicativa, generos, exibivel, cinemateca, null, 0L, StatusAprovacao.APROVADO, null);
    }

    public ObraAudiovisualResponse(
            Long id,
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            String detalhesUrl,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos,
            Boolean exibivel) {
        this(id, titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, detalhesUrl, dataInicioExibicao, dataFimExibicao,
                classificacaoIndicativa, generos, exibivel, null, null, 0L, StatusAprovacao.APROVADO, null);
    }

    public ObraAudiovisualResponse(
            Long id,
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos,
            Boolean exibivel) {
        this(id, titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, null, dataInicioExibicao, dataFimExibicao,
                classificacaoIndicativa, generos, exibivel, null, null, 0L, StatusAprovacao.APROVADO, null);
    }

    public ObraAudiovisualResponse comCinemateca(CinematecaResponse detalhes) {
        return new ObraAudiovisualResponse(id, titulo, tituloOriginal, diretor, sinopse, anoProducao,
                idiomaOriginal, posterUrl, bannerUrl, detalhesUrl, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, exibivel, detalhes,
                mediaAvaliacoes, totalAvaliacoes, statusAprovacao, dataEntradaCatalogo);
    }

    public ObraAudiovisualResponse comAvaliacoes(BigDecimal media, Long total) {
        return new ObraAudiovisualResponse(id, titulo, tituloOriginal, diretor, sinopse, anoProducao,
                idiomaOriginal, posterUrl, bannerUrl, detalhesUrl, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, exibivel, cinemateca,
                media, total, statusAprovacao, dataEntradaCatalogo);
    }
}
