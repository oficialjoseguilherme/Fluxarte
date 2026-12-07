package br.labprog.fluxarte.dto.response;

import br.labprog.fluxarte.model.enums.StatusAprovacao;

import java.time.LocalDateTime;
import java.util.UUID;

public record SolicitacaoProdutorResponse(
        Long id,
        UUID usuarioId,
        String usuarioNome,
        String usuarioEmail,
        StatusAprovacao status,
        String justificativa,
        String motivoRejeicao,
        LocalDateTime solicitadoEm,
        LocalDateTime avaliadoEm,
        UUID avaliadoPorId
) {
}
