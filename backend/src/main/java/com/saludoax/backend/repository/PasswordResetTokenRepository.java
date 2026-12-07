package com.saludoax.backend.repository;

import com.saludoax.backend.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usado = true WHERE t.id = ?1 AND t.usado = false")
    int marcarUsado(Long id);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usado = true WHERE t.usuarioId = ?1 AND t.usado = false")
    int invalidarPendientes(Long usuarioId);

    @Modifying
    @Query("DELETE FROM PasswordResetToken t WHERE t.expiraEn < ?1")
    int eliminarExpirados(LocalDateTime limite);
}
