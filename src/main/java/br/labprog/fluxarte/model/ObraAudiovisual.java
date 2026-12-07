package br.labprog.fluxarte.model;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "obra_audiovisual")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"generos", "midias", "eventoObras",
        "progressos", "historicos", "recomendacoes", "produtor", "avaliadoPor"})
public class ObraAudiovisual {

    private static final Pattern PADRAO_SIGLA_UF = Pattern.compile("(?i)(?:\\(|_)([A-Z]{2})(?:\\)|\\b)");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String titulo;

    @Column(name = "titulo_original", length = 255)
    private String tituloOriginal;

    @Column(length = 500)
    private String diretor;

    @Column(columnDefinition = "TEXT")
    private String sinopse;

    @Column(name = "ano_producao")
    private Integer anoProducao;

    @Column(name = "idioma_original", length = 10)
    private String idiomaOriginal;

    @Column(name = "poster_url")
    private String posterUrl;

    @Column(name = "banner_url")
    private String bannerUrl;

    @Column(name = "detalhes_url", length = 500)
    private String detalhesUrl;

    private String origem;

    @Column(name = "id_externo")
    private Long idExterno;

    @Column(name = "duracao_segundos")
    private Integer duracaoSegundos;

    @Column(nullable = false)
    private Boolean disponivel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusObra status;

    @Column(name = "data_inicio_exibicao")
    private LocalDateTime dataInicioExibicao;

    @Column(name = "data_fim_exibicao")
    private LocalDateTime dataFimExibicao;

    @Enumerated(EnumType.STRING)
    @Column(name = "classificacao_indicativa", nullable = false, length = 20)
    private ClassificacaoIndicativa classificacaoIndicativa;

    @Column(name = "estado_origem", length = 2)
    private String estadoOrigem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produtor_id")
    private Usuario produtor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_aprovacao", nullable = false, length = 20)
    @Builder.Default
    private StatusAprovacao statusAprovacao = StatusAprovacao.APROVADO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliado_por_id")
    private Usuario avaliadoPor;

    @Column(name = "avaliado_em")
    private LocalDateTime avaliadoEm;

    @Column(name = "motivo_rejeicao", columnDefinition = "TEXT")
    private String motivoRejeicao;

    @CreationTimestamp 
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @UpdateTimestamp 
    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    @ManyToMany
    @JoinTable(
            name = "obra_genero",
            joinColumns = @JoinColumn(name = "obra_id"),
            inverseJoinColumns = @JoinColumn(name = "genero_id")
    )
    @Builder.Default
    private Set<GeneroObra> generos = new HashSet<>();

    @OneToMany(mappedBy = "obra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<MidiaStreaming> midias = new ArrayList<>();

    @OneToMany(mappedBy = "obra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<EventoObra> eventoObras = new ArrayList<>();

    @OneToMany(mappedBy = "obra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProgressoVisualizacao> progressos = new ArrayList<>();

    @OneToMany(mappedBy = "obra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HistoricoVisualizacao> historicos = new ArrayList<>();

    @OneToMany(mappedBy = "obra", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Recomendacao> recomendacoes = new ArrayList<>();

    @Transient
    public boolean isExibivelEm(LocalDateTime momento) {
        if (dataInicioExibicao != null && momento.isBefore(dataInicioExibicao)) {
            return false;
        }
        if (dataFimExibicao != null && momento.isAfter(dataFimExibicao)) {
            return false;
        }
        return Boolean.TRUE.equals(disponivel)
                && status == StatusObra.ATIVO
                && (statusAprovacao == null || statusAprovacao == StatusAprovacao.APROVADO);
    }

    @Transient
    public String getEstadoOrigemEfetivo() {
        if (estadoOrigem != null && !estadoOrigem.isBlank()) {
            return UnidadeFederativa.buscarPorSigla(estadoOrigem)
                    .map(Enum::name)
                    .orElse(null);
        }
        if (titulo == null) {
            return null;
        }
        Matcher matcher = PADRAO_SIGLA_UF.matcher(titulo);
        while (matcher.find()) {
            String candidata = matcher.group(1).toUpperCase();
            if (UnidadeFederativa.isValida(candidata)) {
                return candidata;
            }
        }
        return null;
    }
}
