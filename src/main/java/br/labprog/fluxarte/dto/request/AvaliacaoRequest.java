package br.labprog.fluxarte.dto.request;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AvaliacaoRequest(
        @NotNull(message = "A nota é obrigatória.")
        BigDecimal nota
) {
}
