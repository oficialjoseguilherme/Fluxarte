package br.labprog.fluxarte.dto.request;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.validation.UfValida;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.Set;

public record ObraAudiovisualRequest(
        @NotBlank(message = "O título da obra é obrigatório") @Size(max = 225, message = "O título não pode exceder 225 caracteres") String titulo,

        @Size(max = 225, message = "O título original não pode exceder 225 caracteres") String tituloOriginal,

        @Size(max = 500, message = "O nome do diretor não pode exceder 500 caracteres") String diretor,

        String sinopse,

        @Min(value = 1800, message = "O ano de produção não pode ser anterior a 1800") Integer anoProducao,

        @Size(max = 10, message = "O código de idioma deve ter no máximo 10 caracteres") String idiomaOriginal,

        String posterUrl,
        String bannerUrl,
        String detalhesUrl,

        Boolean disponivel,

        @NotNull(message = "O status da obra é obrigatório") StatusObra status,

        LocalDateTime dataInicioExibicao,
        LocalDateTime dataFimExibicao,

        @NotNull(message = "A classificação indicativa é obrigatória") ClassificacaoIndicativa classificacaoIndicativa,

        Set<NomeGenero> generos,

        @UfValida String estadoOrigem,

        @Min(value = 1, message = "A duração deve ser maior que zero") Integer duracaoSegundos,

        String linkVideoEduplay,

        String linkVideoTrailer,

        String linkVideoDirecao) {

    public ObraAudiovisualRequest(
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            Boolean disponivel,
            StatusObra status,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos) {
        this(titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, null, disponivel, status, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, null, null, null, null, null);
    }

    public ObraAudiovisualRequest(
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            String detalhesUrl,
            Boolean disponivel,
            StatusObra status,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos) {
        this(titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, detalhesUrl, disponivel, status, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, null, null, null, null, null);
    }

    public ObraAudiovisualRequest(
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            String detalhesUrl,
            Boolean disponivel,
            StatusObra status,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos,
            String estadoOrigem,
            Integer duracaoSegundos) {
        this(titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, detalhesUrl, disponivel, status, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, estadoOrigem, duracaoSegundos, null, null, null);
    }

    public ObraAudiovisualRequest(
            String titulo,
            String tituloOriginal,
            String diretor,
            String sinopse,
            Integer anoProducao,
            String idiomaOriginal,
            String posterUrl,
            String bannerUrl,
            String detalhesUrl,
            Boolean disponivel,
            StatusObra status,
            LocalDateTime dataInicioExibicao,
            LocalDateTime dataFimExibicao,
            ClassificacaoIndicativa classificacaoIndicativa,
            Set<NomeGenero> generos,
            String estadoOrigem,
            Integer duracaoSegundos,
            String linkVideoEduplay) {
        this(titulo, tituloOriginal, diretor, sinopse, anoProducao, idiomaOriginal,
                posterUrl, bannerUrl, detalhesUrl, disponivel, status, dataInicioExibicao,
                dataFimExibicao, classificacaoIndicativa, generos, estadoOrigem, duracaoSegundos,
                linkVideoEduplay, null, null);
    }

    public ObraAudiovisualRequest {
        if (titulo != null)
            titulo = titulo.trim();
        if (diretor != null)
            diretor = diretor.trim();
        if (estadoOrigem != null) {
            String ufLimpa = estadoOrigem.trim();
            estadoOrigem = ufLimpa.isEmpty() ? null : ufLimpa.toUpperCase();
        }
        if (linkVideoEduplay != null) {
            String linkLimpo = linkVideoEduplay.trim();
            linkVideoEduplay = linkLimpo.isEmpty() ? null : linkLimpo;
        }
        if (linkVideoTrailer != null) {
            String trailerLimpo = linkVideoTrailer.trim();
            linkVideoTrailer = trailerLimpo.isEmpty() ? null : trailerLimpo;
        }
        if (linkVideoDirecao != null) {
            String direcaoLimpa = linkVideoDirecao.trim();
            linkVideoDirecao = direcaoLimpa.isEmpty() ? null : direcaoLimpa;
        }
        if (disponivel == null)
            disponivel = false;
        if (status == null)
            status = StatusObra.RASCUNHO;
    }

    @AssertTrue(message = "O ano de produção não pode ser no futuro")
    public boolean isAnoProducaoValido() {
        if (anoProducao == null)
            return true;
        return anoProducao <= Year.now().getValue();
    }

    @AssertTrue(message = "A data final de exibição não pode ser anterior à data de início")
    public boolean isJanelaExibicaoValida() {
        if (dataInicioExibicao != null && dataFimExibicao != null) {
            return !dataFimExibicao.isBefore(dataInicioExibicao);
        }
        return true;
    }
}
