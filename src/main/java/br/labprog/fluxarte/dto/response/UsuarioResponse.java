package br.labprog.fluxarte.dto.response;

import br.labprog.fluxarte.model.enums.TipoUsuario;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UsuarioResponse(
    UUID id,
    String nome,
    String email,
    String nomeExibicao,
    LocalDate dataNascimento,
    Boolean aceitaConteudoAdulto,
    TipoUsuario tipoUsuario,
    Boolean ativo,
    String estado
) {
    public UsuarioResponse(
            UUID id,
            String nome,
            String email,
            String nomeExibicao,
            LocalDate dataNascimento,
            Boolean aceitaConteudoAdulto,
            TipoUsuario tipoUsuario,
            Boolean ativo) {
        this(id, nome, email, nomeExibicao, dataNascimento, aceitaConteudoAdulto, tipoUsuario, ativo, null);
    }

    public UsuarioResponse(UUID id, String nomeExibicao, TipoUsuario tipoUsuario) {
        this(id, null, null, nomeExibicao, null, null, tipoUsuario, null, null);
    }
}
