package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegracionBase {

    static final String CLAVE_PACIENTE = "Paciente123!";
    static final String CLAVE_MEDICO = "Medico123!";
    static final String CLAVE_ADMIN = "Admin123!";

    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("saludoax")
            .withUsername("pruebas")
            .withPassword("pruebas");

    static {
        MYSQL.start();
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registro.add("spring.datasource.username", MYSQL::getUsername);
        registro.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected String login(String email, String clave) throws Exception {
        String cuerpo = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", clave))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(cuerpo).get("token").asText();
    }

    protected String json(Object valor) throws Exception {
        return objectMapper.writeValueAsString(valor);
    }

    protected JsonNode leer(String contenido) throws Exception {
        return objectMapper.readTree(contenido);
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected Long idPaciente(String email) {
        return jdbc.queryForObject("SELECT p.id FROM pacientes p JOIN usuarios u ON u.id = p.usuario_id WHERE u.email = ?",
                Long.class, email);
    }

    protected Long idMedico(String email) {
        return jdbc.queryForObject("SELECT m.id FROM medicos m JOIN usuarios u ON u.id = m.usuario_id WHERE u.email = ?",
                Long.class, email);
    }

    protected Long crearMedicoAislado(String email) {
        jdbc.update("INSERT INTO usuarios (email, nombre, password_hash, rol_id, activo) "
                + "VALUES (?, ?, 'sin-acceso', (SELECT id FROM roles WHERE nombre = 'MEDICO'), TRUE)", email, email);
        Long usuarioId = jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, email);
        jdbc.update("INSERT INTO medicos (usuario_id, nombre, especialidad, disponible) VALUES (?, ?, 'Medicina General', TRUE)",
                usuarioId, email);
        return idMedico(email);
    }

    protected LocalDate lunesFuturo(int semanas) {
        return LocalDate.now().plusWeeks(semanas).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }
}
