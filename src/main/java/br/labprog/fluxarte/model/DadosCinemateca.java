package br.labprog.fluxarte.model;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Getter
@Table(name = "dados_cinemateca")
public class DadosCinemateca {
    @Id private Long obraId;
    private String uf;
    private String statusPublicacaoOrigem;
    private Boolean exibirEmCinemateca;
    private Integer posicao;
    private String imagemFile;
    private String linkVotacao;
    private LocalDateTime inicioVotacao;
    private LocalDateTime fimVotacao;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> tags;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> rotulos;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> fichaTecnica;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> registroOriginal;

    @ManyToMany
    @JoinTable(name = "cinemateca_obra_programacao",
            joinColumns = @JoinColumn(name = "obra_id"),
            inverseJoinColumns = @JoinColumn(name = "programacao_id"))
    private List<ProgramacaoCinemateca> programacao;
}
