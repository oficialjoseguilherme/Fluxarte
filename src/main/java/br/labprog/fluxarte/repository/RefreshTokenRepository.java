package br.labprog.fluxarte.repository;

import br.labprog.fluxarte.model.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenAndRevogadoFalse(String token);

    Optional<RefreshToken> findByToken(String token);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshToken t where t.token = :token")
    Optional<RefreshToken> buscarParaRotacionar(@Param("token") String token);


    List<RefreshToken> findByUsuarioIdAndRevogadoFalse(UUID usuarioId);
}
