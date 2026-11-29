package br.labprog.fluxarte.dto.response;

import java.util.Set;

public record ObrasInteresseResponse(
        Set<Long> obraIds
) {}
