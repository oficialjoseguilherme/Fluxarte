package br.labprog.fluxarte.dto.auth;

import br.labprog.fluxarte.model.enums.TipoUsuario;

import java.time.LocalDate;

public record RegistroRequest(String nome, String email, String senha, LocalDate dataNascimento, TipoUsuario tipoUsuario) {
    public RegistroRequest(String nome, String email, String senha, LocalDate dataNascimento) {
        this(nome, email, senha, dataNascimento, null);
    }
}