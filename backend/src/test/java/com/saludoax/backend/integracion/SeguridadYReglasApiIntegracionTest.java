package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.saludoax.backend.controller.AuthController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeguridadYReglasApiIntegracionTest extends IntegracionBase {

    @Test
    void loginDeUsuarioDesactivadoDevuelve403() throws Exception {
        jdbc.update("UPDATE usuarios SET activo = 0 WHERE email = 'paciente10@correo.com'");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "paciente10@correo.com", "password", CLAVE_PACIENTE))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Cuenta desactivada"));
    }

    @Test
    void tokenPrevioDeUsuarioDesactivadoDevuelve401() throws Exception {
        String token = login("paciente9@correo.com", CLAVE_PACIENTE);
        mockMvc.perform(get("/api/pacientes/mi-perfil").header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        jdbc.update("UPDATE usuarios SET activo = 0 WHERE email = 'paciente9@correo.com'");

        mockMvc.perform(get("/api/pacientes/mi-perfil").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinCabeceraDevuelve401EnJson() throws Exception {
        mockMvc.perform(get("/api/pacientes/mi-perfil"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void pacienteNoVePerfilAjeno() throws Exception {
        String token = login("paciente1@correo.com", CLAVE_PACIENTE);

        mockMvc.perform(get("/api/pacientes/" + idPaciente("paciente2@correo.com")).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permiso para realizar esta accion"));
        mockMvc.perform(get("/api/pacientes/" + idPaciente("paciente1@correo.com")).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void medicoSoloVePacientesConCitaPropia() throws Exception {
        Long medicoId = idMedico("medico1@saludoax.com");
        Long conCita = jdbc.queryForObject("SELECT MIN(paciente_id) FROM citas WHERE medico_id = ?", Long.class, medicoId);
        Long sinCita = jdbc.queryForObject("SELECT MIN(id) FROM pacientes WHERE id NOT IN "
                + "(SELECT paciente_id FROM citas WHERE medico_id = ?)", Long.class, medicoId);
        String token = login("medico1@saludoax.com", CLAVE_MEDICO);

        mockMvc.perform(get("/api/pacientes/" + sinCita).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pacientes/" + conCita).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/pacientes").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/citas").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservaDobleFueraDeHorarioYCancelacion() throws Exception {
        Long medicoId = idMedico("medico1@saludoax.com");
        LocalTime inicio = jdbc.queryForObject("SELECT MIN(hora_inicio) FROM horarios_medico "
                + "WHERE medico_id = ? AND dia_semana = 'LUNES'", LocalTime.class, medicoId);
        LocalDate lunes = lunesFuturo(3);
        String fechaHora = lunes.atTime(inicio.plusHours(1)).toString() + ":00";
        String p1 = login("paciente1@correo.com", CLAVE_PACIENTE);
        String p2 = login("paciente2@correo.com", CLAVE_PACIENTE);
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);

        String creada = mockMvc.perform(post("/api/citas").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora,
                                "presionSistolica", 130, "presionDiastolica", 85, "pesoKg", 70,
                                "contextoSalud", "Dolor de cabeza"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn().getResponse().getContentAsString();
        long citaId = leer(creada).get("id").asLong();

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El horario seleccionado ya esta ocupado"));

        String disponibilidad = mockMvc.perform(get("/api/medicos/" + medicoId + "/disponibilidad")
                        .param("fecha", lunes.toString()).header("Authorization", bearer(p2)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode franjas = leer(disponibilidad);
        String horaReservada = inicio.plusHours(1).toString();
        boolean ocupadaMarcada = false;
        for (JsonNode f : franjas) {
            if (f.get("hora").asText().equals(horaReservada)) {
                ocupadaMarcada = !f.get("disponible").asBoolean();
            }
        }
        assertThat(ocupadaMarcada).isTrue();

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", lunes.minusDays(1).atTime(9, 0) + ":00"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Horario fuera de la agenda del medico"));

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CANCELADA"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Transicion de estado no permitida"));

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora))))
                .andExpect(status().isCreated());
    }

    @Test
    void borrarPacienteConCitasDevuelve409() throws Exception {
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);

        mockMvc.perform(delete("/api/pacientes/" + idPaciente("paciente3@correo.com")).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    void recuperarRespondeIgualExistaONoElCorreo() throws Exception {
        for (String correo : new String[]{"paciente4@correo.com", "nadie@correo.com"}) {
            mockMvc.perform(post("/api/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", correo))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mensaje").value(AuthController.MENSAJE_RECUPERACION));
        }
    }

    @Test
    void altaDeMedicoValidaHorariosYCedulaUnica() throws Exception {
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);
        Map<String, Object> base = Map.of(
                "nombre", "Dra. Integracion",
                "email", "integracion1@saludoax.com",
                "password", "Medico123!",
                "cedula", "CED-INT-1",
                "consultorio", "3",
                "horarios", java.util.List.of(Map.of("diaSemana", "LUNES", "horaInicio", "8am", "horaFin", "12:00")));

        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(base)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detalle['horarios[0].horaInicio']").exists());

        Map<String, Object> valido = new java.util.HashMap<>(base);
        valido.put("horarios", java.util.List.of(Map.of("diaSemana", "LUNES", "horaInicio", "08:00", "horaFin", "12:00")));
        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(valido)))
                .andExpect(status().isCreated());

        valido.put("email", "integracion2@saludoax.com");
        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(valido)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un medico con esa cedula"));
    }

    @Test
    void logoutSinCabeceraDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isBadRequest());
    }
}
