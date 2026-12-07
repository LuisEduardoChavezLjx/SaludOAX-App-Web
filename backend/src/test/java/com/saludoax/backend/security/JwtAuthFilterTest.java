package com.saludoax.backend.security;

import com.saludoax.backend.model.Usuario;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthFilterTest {

    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-07T04:36:08.700Z"), ZONA);

    private static Date iatJwt(Clock reloj) {
        return Date.from(reloj.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    @Test
    void aceptaTokenEmitidoEnElMismoSegundoDelCambio() {
        LocalDateTime cambio = LocalDateTime.now(RELOJ);

        assertThat(JwtAuthFilter.emitidoDespuesDelCambio(iatJwt(RELOJ), cambio, ZONA)).isTrue();
    }

    @Test
    void aceptaTokenEmitidoDespuesDelCambio() {
        LocalDateTime cambio = LocalDateTime.now(RELOJ);
        Clock despues = Clock.offset(RELOJ, Duration.ofSeconds(1));

        assertThat(JwtAuthFilter.emitidoDespuesDelCambio(iatJwt(despues), cambio, ZONA)).isTrue();
    }

    @Test
    void rechazaTokenEmitidoAntesDelCambio() {
        LocalDateTime cambio = LocalDateTime.now(RELOJ);
        Clock antes = Clock.offset(RELOJ, Duration.ofSeconds(-1));

        assertThat(JwtAuthFilter.emitidoDespuesDelCambio(iatJwt(antes), cambio, ZONA)).isFalse();
    }

    @Test
    void usuarioGuardaElCambioSinFraccionParaQueMysqlNoLoRedondeeAlSegundoSiguiente() {
        Usuario usuario = new Usuario();
        usuario.setPasswordChangedAt(LocalDateTime.now(RELOJ));

        assertThat(usuario.getPasswordChangedAt().getNano()).isZero();
        assertThat(JwtAuthFilter.emitidoDespuesDelCambio(iatJwt(RELOJ), usuario.getPasswordChangedAt(), ZONA)).isTrue();
    }
}
