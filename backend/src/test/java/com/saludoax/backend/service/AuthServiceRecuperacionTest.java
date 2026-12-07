package com.saludoax.backend.service;

import com.saludoax.backend.controller.AuthController;
import com.saludoax.backend.dto.RecuperarRequest;
import com.saludoax.backend.model.PasswordResetToken;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.PasswordResetTokenRepository;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.TokenBlacklistRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import com.saludoax.backend.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailSendException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceRecuperacionTest {

    private UsuarioRepository usuarioRepository;
    private PasswordResetTokenRepository resetRepository;
    private EmailService emailService;
    private AuthService servicio;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        resetRepository = mock(PasswordResetTokenRepository.class);
        emailService = mock(EmailService.class);
        servicio = new AuthService(usuarioRepository, mock(RolRepository.class), mock(PacienteRepository.class),
                mock(PasswordEncoder.class), mock(AuthenticationManager.class), mock(JwtUtil.class),
                mock(TokenBlacklistRepository.class), resetRepository, emailService);
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setEmail("existe@correo.com");
        when(usuarioRepository.findByEmail("existe@correo.com")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmail("noexiste@correo.com")).thenReturn(Optional.empty());
    }

    @Test
    void correoInexistenteNoGeneraTokenNiCorreo() {
        servicio.solicitarRecuperacion("noexiste@correo.com");

        verify(resetRepository, never()).save(any());
        verify(emailService, never()).enviarCorreoReset(anyString(), anyString());
    }

    @Test
    void correoExistenteInvalidaPreviosYEnviaCorreo() {
        servicio.solicitarRecuperacion("existe@correo.com");

        verify(resetRepository).invalidarPendientes(3L);
        verify(resetRepository).save(any(PasswordResetToken.class));
        verify(emailService).enviarCorreoReset(eq("existe@correo.com"), anyString());
    }

    @Test
    void fallaSmtpNoRompeLaSolicitud() {
        doThrow(new MailSendException("smtp caido")).when(emailService).enviarCorreoReset(anyString(), anyString());

        assertThatCode(() -> servicio.solicitarRecuperacion("existe@correo.com")).doesNotThrowAnyException();
    }

    @Test
    void controladorRespondeLoMismoExistaONoElCorreo() {
        AuthController controlador = new AuthController(servicio);
        RecuperarRequest existe = new RecuperarRequest();
        existe.setEmail("existe@correo.com");
        RecuperarRequest noExiste = new RecuperarRequest();
        noExiste.setEmail("noexiste@correo.com");
        doThrow(new MailSendException("smtp caido")).when(emailService).enviarCorreoReset(anyString(), anyString());

        ResponseEntity<Map<String, String>> a = controlador.recuperar(existe);
        ResponseEntity<Map<String, String>> b = controlador.recuperar(noExiste);

        assertThat(a.getStatusCode().value()).isEqualTo(200);
        assertThat(b.getStatusCode().value()).isEqualTo(200);
        assertThat(a.getBody()).isEqualTo(b.getBody());
        assertThat(a.getBody().get("mensaje")).isEqualTo(AuthController.MENSAJE_RECUPERACION);
    }
}
