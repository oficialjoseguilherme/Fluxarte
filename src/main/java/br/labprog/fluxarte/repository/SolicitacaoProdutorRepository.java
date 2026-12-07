package br.labprog.fluxarte.repository;

import br.labprog.fluxarte.model.SolicitacaoProdutor;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoProdutorRepository extends JpaRepository<SolicitacaoProdutor, Long> {

    boolean existsByUsuarioIdAndStatus(UUID usuarioId, StatusAprovacao status);

    @EntityGraph(attributePaths = {"usuario", "avaliadoPor"})
    Optional<SolicitacaoProdutor> findFirstByUsuarioIdOrderBySolicitadoEmDesc(UUID usuarioId);

    @EntityGraph(attributePaths = {"usuario", "avaliadoPor"})
    List<SolicitacaoProdutor> findByStatusOrderBySolicitadoEmAsc(StatusAprovacao status);

    @Override
    @EntityGraph(attributePaths = {"usuario", "avaliadoPor"})
    Optional<SolicitacaoProdutor> findById(Long id);
}
