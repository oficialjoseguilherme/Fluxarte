package br.labprog.fluxarte.dto.response;

import br.labprog.fluxarte.model.enums.FormatoMidia;
import br.labprog.fluxarte.model.enums.Resolucao;
import br.labprog.fluxarte.model.enums.TipoMidia;
import br.labprog.fluxarte.model.enums.TipoPlayer;
import com.fasterxml.jackson.annotation.JsonInclude;

public record MidiaStreamingResponse(
    Long id,
    Long obraId,
    TipoMidia tipoMidia,
    TipoPlayer playerType,
    String eduplayEmbedUrl,
    String cdnStreamUrl,
    Resolucao resolucao,
    FormatoMidia formato,
    Integer duracaoSegundos,
    String thumbsSpriteUrl,
    @JsonInclude(JsonInclude.Include.NON_NULL) String playerExternoUrl
) {
    public MidiaStreamingResponse(Long id, Long obraId, TipoMidia tipoMidia, TipoPlayer playerType,
            String eduplayEmbedUrl, String cdnStreamUrl, Resolucao resolucao, FormatoMidia formato,
            Integer duracaoSegundos, String thumbsSpriteUrl) {
        this(id, obraId, tipoMidia, playerType, eduplayEmbedUrl, cdnStreamUrl, resolucao, formato,
                duracaoSegundos, thumbsSpriteUrl, null);
    }
}
