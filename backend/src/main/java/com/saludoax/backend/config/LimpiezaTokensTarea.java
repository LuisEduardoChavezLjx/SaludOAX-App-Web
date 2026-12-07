package com.saludoax.backend.config;

import com.saludoax.backend.repository.PasswordResetTokenRepository;
import com.saludoax.backend.repository.TokenBlacklistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class LimpiezaTokensTarea {

    private static final Logger log = LoggerFactory.getLogger(LimpiezaTokensTarea.class);

    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public LimpiezaTokensTarea(TokenBlacklistRepository tokenBlacklistRepository,
                               PasswordResetTokenRepository passwordResetTokenRepository) {
        this.tokenBlacklistRepository = tokenBlacklistRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Scheduled(cron = "${app.limpieza-tokens.cron:0 0 3 * * *}")
    @Transactional
    public void limpiarExpirados() {
        LocalDateTime ahora = LocalDateTime.now();
        int listaNegra = tokenBlacklistRepository.eliminarExpirados(ahora);
        int recuperacion = passwordResetTokenRepository.eliminarExpirados(ahora);
        log.info("Limpieza de tokens expirados: {} de lista negra, {} de recuperacion", listaNegra, recuperacion);
    }
}
