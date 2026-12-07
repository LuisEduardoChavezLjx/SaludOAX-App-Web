package com.saludoax.backend.config;

import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdministradorInicialTest {

    private static final String CONTRASENA = "Admin-Segura-2026!";

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder encoder;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        encoder = mock(PasswordEncoder.class);
        when(encoder.encode(CONTRASENA)).thenReturn("hash");
        when(rolRepository.findByNombre("ADMIN")).thenReturn(Optional.of(new Rol(1L, "ADMIN")));
    }

    private AdministradorInicial crear(String email, String contrasena) {
        return new AdministradorInicial(usuarioRepository, rolRepository, encoder, email, contrasena, "Administrador SaludOAX");
    }

    @Test
    void creaElAdministradorCuandoNoExisteNinguno() {
        crear(" admin@saludoax.me ", CONTRASENA).run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("admin@saludoax.me");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hash");
        assertThat(captor.getValue().getRol().getNombre()).isEqualTo("ADMIN");
    }

    @Test
    void noHaceNadaSiYaHayAdministrador() {
        when(usuarioRepository.existsByRolNombre("ADMIN")).thenReturn(true);

        crear("admin@saludoax.me", CONTRASENA).run();

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void noCreaNadaSinVariablesConfiguradas() {
        crear("", "").run();

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rechazaContrasenaDebil() {
        assertThatThrownBy(() -> crear("admin@saludoax.me", "Admin123!").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("12 caracteres");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rechazaCorreoDeUnUsuarioExistente() {
        when(usuarioRepository.existsByEmail("paciente1@correo.com")).thenReturn(true);

        assertThatThrownBy(() -> crear("paciente1@correo.com", CONTRASENA).run())
                .isInstanceOf(IllegalStateException.class);
    }
}
