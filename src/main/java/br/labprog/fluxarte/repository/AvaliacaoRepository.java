package br.labprog.fluxarte.repository;

import br.labprog.fluxarte.model.Avaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    Optional<Avaliacao> findByUsuarioIdAndObraId(UUID usuarioId, Long obraId);

    void deleteByUsuarioIdAndObraId(UUID usuarioId, Long obraId);

    @Query("""
            SELECT a.obra.id AS obraId, AVG(a.nota) AS media, COUNT(a) AS total
            FROM Avaliacao a
            WHERE a.obra.id = :obraId
            GROUP BY a.obra.id
            """)
    Optional<ResumoNotaObra> obterResumoPorObraId(@Param("obraId") Long obraId);

    @Query("""
            SELECT a.obra.id AS obraId, AVG(a.nota) AS media, COUNT(a) AS total
            FROM Avaliacao a
            WHERE a.obra.id IN :obraIds
            GROUP BY a.obra.id
            """)
    List<ResumoNotaObra> obterResumosPorObraIds(@Param("obraIds") Collection<Long> obraIds);

    interface ResumoNotaObra {
        Long getObraId();
        Double getMedia();
        Long getTotal();
    }
}
