package br.labprog.fluxarte.dto.request;

import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.validation.UfValida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ConcluirOnboardingRequest(
        @NotBlank @UfValida String estado,
        @NotNull Set<@NotNull NomeGenero> generos,
        @NotNull @Size(min = 3) Set<@NotNull @Positive Long> obraIds
) {}
