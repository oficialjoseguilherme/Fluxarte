package br.labprog.fluxarte.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record AtualizarObrasInteresseRequest(
        @NotNull Set<Long> obraIds
) {}
