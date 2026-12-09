package br.labprog.fluxarte.repository;

import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.StatusObra;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ObraAudiovisualRepository extends JpaRepository<ObraAudiovisual, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from ObraAudiovisual o where o.id = :id")
    Optional<ObraAudiovisual> buscarParaAtualizarFavoritos(@Param("id") Long id);

    @Modifying
    @Query(value = "delete from usuario_favorito where obra_id = :id", nativeQuery = true)
    void excluirVinculosDeFavoritos(@Param("id") Long id);

    Page<ObraAudiovisual> findByTituloContainingIgnoreCaseOrDiretorContainingIgnoreCase(
            String titulo, String diretor, Pageable pagina);

    @Override
    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findAll();

    @Override
    @EntityGraph(attributePaths = {"generos"})
    Optional<ObraAudiovisual> findById(Long id);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByTituloContainingIgnoreCase(String titulo);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByTituloContainingIgnoreCaseAndStatusAndStatusAprovacao(
            String titulo, StatusObra status, StatusAprovacao statusAprovacao);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByDiretorContainingIgnoreCase(String diretor);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByDiretorContainingIgnoreCaseAndStatusAndStatusAprovacao(
            String diretor, StatusObra status, StatusAprovacao statusAprovacao);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByStatus(StatusObra status);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByStatusAndStatusAprovacao(StatusObra status, StatusAprovacao statusAprovacao);

    @EntityGraph(attributePaths = {"generos"})
    List<ObraAudiovisual> findByStatusAprovacao(StatusAprovacao statusAprovacao);

    @EntityGraph(attributePaths = {"generos"})
    @Query("""
            SELECT o FROM ObraAudiovisual o
            WHERE o.disponivel = true
              AND o.status = :status
              AND o.statusAprovacao = br.labprog.fluxarte.model.enums.StatusAprovacao.APROVADO
              AND (o.dataInicioExibicao IS NULL OR o.dataInicioExibicao <= :agora)
              AND (o.dataFimExibicao IS NULL OR o.dataFimExibicao >= :agora)
            """)
    List<ObraAudiovisual> findExibiveis(@Param("agora") LocalDateTime agora,
                                        @Param("status") StatusObra status);
}
