package com.saludoax.backend.config;

import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Component
@Profile("prod")
public class AdministradorInicial implements CommandLineRunner {

    static final String ROL_ADMIN = "ADMIN";
    static final Pattern CONTRASENA_SEGURA = Pattern.compile("^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{12,}$");

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String contrasena;
    private final String nombre;

    public AdministradorInicial(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.admin.email:}") String email,
                                @Value("${app.admin.password:}") String contrasena,
                                @Value("${app.admin.nombre:Administrador SaludOAX}") String nombre) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email == null ? "" : email.trim();
        this.contrasena = contrasena == null ? "" : contrasena;
        this.nombre = nombre;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.existsByRolNombre(ROL_ADMIN)) {
            log.info("Ya existe un administrador; no se crea el administrador inicial");
            return;
        }
        if (email.isEmpty() || contrasena.isEmpty()) {
            log.warn("No hay administrador y faltan APP_ADMIN_EMAIL o APP_ADMIN_PASSWORD; no se crea ninguno");
            return;
        }
        if (!CONTRASENA_SEGURA.matcher(contrasena).matches()) {
            throw new IllegalStateException(
                    "APP_ADMIN_PASSWORD debe tener al menos 12 caracteres, una mayuscula, un numero y un caracter especial");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalStateException("APP_ADMIN_EMAIL ya pertenece a un usuario que no es administrador");
        }
        Rol rol = rolRepository.findByNombre(ROL_ADMIN)
                .orElseThrow(() -> new IllegalStateException("El rol ADMIN no existe"));
        Usuario admin = new Usuario();
        admin.setEmail(email);
        admin.setNombre(nombre);
        admin.setPasswordHash(passwordEncoder.encode(contrasena));
        admin.setRol(rol);
        usuarioRepository.save(admin);
        log.info("Administrador inicial creado con id {}", admin.getId());
    }
}
