package br.labprog.fluxarte.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "programacao_cinemateca")
public class ProgramacaoCinemateca {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String origem;
    private Long idExterno;
    private String tipo;
    private String titulo;
    private String statusPublicacaoOrigem;
    private Boolean competitiva;
    private Boolean paralela;
    private Integer posicao;
    @Column(columnDefinition = "TEXT") private String descricao;
    @Column(columnDefinition = "TEXT") private String tags;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private Boolean dentroHorarioOrigem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Evento evento;
}
