package br.labprog.fluxarte.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "eventos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
@ToString(exclude = "eventoObras")

public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String origem;

    @Column(name = "id_externo")
    private Long idExterno;

    private Integer ano;

    @Column(name = "status_publicacao_origem")
    private String statusPublicacaoOrigem;

    /** Ex.: Festival Guarnice. */
    @Column(nullable = false, length = 200)
    private String nome;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "banner_url")
    private String bannerUrl;

    @OneToMany(mappedBy = "evento", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<EventoObra> eventoObras = new ArrayList<>();
}
