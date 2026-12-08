package br.labprog.fluxarte.repository;

import br.labprog.fluxarte.dto.response.ObraBombandoResponse;
import br.labprog.fluxarte.model.HistoricoVisualizacao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface HistoricoVisualizacaoRepository extends JpaRepository<HistoricoVisualizacao, Long> {

    List<HistoricoVisualizacao> findByUsuarioIdOrderByDataVisualizacaoDescIdDesc(UUID usuarioId);

    @Query("""
            SELECT new br.labprog.fluxarte.dto.response.ObraBombandoResponse(o.id, COUNT(DISTINCT h.usuario.id))
            FROM HistoricoVisualizacao h JOIN h.obra o
            WHERE h.dataVisualizacao BETWEEN :inicio AND :agora
              AND o.disponivel = true
              AND o.status = br.labprog.fluxarte.model.enums.StatusObra.ATIVO
              AND o.statusAprovacao = br.labprog.fluxarte.model.enums.StatusAprovacao.APROVADO
              AND (o.dataInicioExibicao IS NULL OR o.dataInicioExibicao <= :agora)
              AND (o.dataFimExibicao IS NULL OR o.dataFimExibicao >= :agora)
            GROUP BY o.id
            ORDER BY COUNT(DISTINCT h.usuario.id) DESC, MAX(h.dataVisualizacao) DESC, o.id DESC
            """)
    List<ObraBombandoResponse> listarBombando(@Param("inicio") LocalDateTime inicio,
                                               @Param("agora") LocalDateTime agora,
                                               Pageable pagina);
}
