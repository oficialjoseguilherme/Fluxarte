package br.labprog.fluxarte.dto.response;

import java.math.BigDecimal;

public record AvaliacaoResumoResponse(
        BigDecimal media,
        long total,
        BigDecimal minhaNota
) {
}
