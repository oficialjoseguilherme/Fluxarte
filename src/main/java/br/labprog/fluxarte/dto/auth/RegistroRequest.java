package br.labprog.fluxarte.dto.auth;

import br.labprog.fluxarte.model.enums.TipoUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegistroRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 225, message = "O nome não pode exceder 225 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Formato de e-mail inválido")
        @Size(max = 225, message = "O e-mail não pode exceder 225 caracteres")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String senha,

        @NotNull(message = "A data de nascimento é obrigatória")
        @Past(message = "A data de nascimento deve ser uma data no passado")
        LocalDate dataNascimento,

        TipoUsuario tipoUsuario
) {
    public RegistroRequest {
        if (nome != null) nome = nome.trim();
        if (email != null) email = email.trim().toLowerCase();
    }

    public RegistroRequest(String nome, String email, String senha, LocalDate dataNascimento) {
        this(nome, email, senha, dataNascimento, null);
    }
}