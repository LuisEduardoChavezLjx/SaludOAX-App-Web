package com.saludoax.backend.security;

import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTest {

    private UsuarioRepository repositorio;
    private CustomUserDetailsService servicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        repositorio = mock(UsuarioRepository.class);
        servicio = new CustomUserDetailsService(repositorio);
        usuario = new Usuario();
        usuario.setId(7L);
        usuario.setEmail("paciente@correo.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(new Rol(2L, "PACIENTE"));
        when(repositorio.findByEmail("paciente@correo.com")).thenReturn(Optional.of(usuario));
    }

    @Test
    void usuarioActivoQuedaHabilitado() {
        UserDetails detalles = servicio.loadUserByUsername("paciente@correo.com");

        assertThat(detalles.isEnabled()).isTrue();
        assertThat(detalles.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_PACIENTE");
    }

    @Test
    void usuarioDesactivadoQuedaDeshabilitado() {
        usuario.setActivo(false);

        assertThat(servicio.loadUserByUsername("paciente@correo.com").isEnabled()).isFalse();
    }

    @Test
    void usuarioInexistenteLanzaExcepcion() {
        when(repositorio.findByEmail("nadie@correo.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.loadUserByUsername("nadie@correo.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
