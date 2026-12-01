package br.labprog.fluxarte.dto.request;

import br.labprog.fluxarte.validation.UfValida;

public record AtualizarPerfilRequest(
        String nomeExibicao,
        Boolean aceitaConteudoAdulto,
        @UfValida
        String estado
) {
    public AtualizarPerfilRequest(String nomeExibicao, Boolean aceitaConteudoAdulto) {
        this(nomeExibicao, aceitaConteudoAdulto, null);
    }
}