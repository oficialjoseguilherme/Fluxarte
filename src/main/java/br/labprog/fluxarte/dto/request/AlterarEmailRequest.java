package br.labprog.fluxarte.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record AlterarEmailRequest(
        @NotBlank @Email(message = "Informe um e-mail válido.") @Size(max = 225) String email,
        @NotBlank(message = "Informe a senha atual.") String senhaAtual
) {
    public AlterarEmailRequest {
        if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
    }
}
