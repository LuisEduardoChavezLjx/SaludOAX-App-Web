package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.saludoax.backend.repository.TurnoSalaEsperaProjection;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TriajeIntegracionTest extends IntegracionBase {

    @Autowired
    private TurnoSalaEsperaRepository turnoRepository;

    private Long crearTurno(Long medicoId, Long pacienteId, String fechaHora, String gravedad, int minutos,
                            String llegada, String estadoTurno) {
        jdbc.update("INSERT INTO citas (paciente_id, medico_id, fecha_hora, estado) VALUES (?, ?, ?, 'PENDIENTE')",
                pacienteId, medicoId, fechaHora);
        Long citaId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, "
                        + "tiempo_sugerido_min, origen) VALUES (?, ?, ?, ?, ?, 'RESPALDO')",
                citaId, minutos, gravedad, gravedad, minutos);
        jdbc.update("INSERT INTO turnos_sala_espera (cita_id, estado, hora_llegada) VALUES (?, ?, ?)",
                citaId, estadoTurno, llegada);
        return citaId;
    }

    @Test
    void ordenaPorGravedadYLlegadaConPosicionYTiempoAcumulado() throws Exception {
        Long medicoId = idMedico("medico5@saludoax.com");
        Long leveTemprano = crearTurno(medicoId, idPaciente("paciente1@correo.com"), "2031-01-06 09:00:00",
                "LEVE", 15, "2031-01-06 08:00:00", "ESPERANDO");
        Long leveTardio = crearTurno(medicoId, idPaciente("paciente2@correo.com"), "2031-01-06 09:30:00",
                "LEVE", 15, "2031-01-06 08:05:00", "ESPERANDO");
        Long moderada = crearTurno(medicoId, idPaciente("paciente3@correo.com"), "2031-01-06 10:00:00",
                "MODERADA", 25, "2031-01-06 08:10:00", "ESPERANDO");
        Long urgente = crearTurno(medicoId, idPaciente("paciente4@correo.com"), "2031-01-06 10:30:00",
                "URGENTE", 40, "2031-01-06 08:30:00", "ESPERANDO");
        crearTurno(medicoId, idPaciente("paciente5@correo.com"), "2031-01-06 11:00:00",
                "URGENTE", 40, "2031-01-06 07:00:00", "FINALIZADO");

        List<TurnoSalaEsperaProjection> fila = turnoRepository.listarConTriageYPosicion(
                medicoId, List.of("ESPERANDO", "EN_CONSULTA"));

        assertThat(fila).extracting(TurnoSalaEsperaProjection::getCitaId)
                .containsExactly(urgente, moderada, leveTemprano, leveTardio);
        assertThat(fila).extracting(TurnoSalaEsperaProjection::getPosicion).containsExactly(1, 2, 3, 4);
        assertThat(fila).extracting(TurnoSalaEsperaProjection::getMinutosEsperaEstimados)
                .containsExactly(0, 40, 65, 80);

        assertThat(turnoRepository.buscarConTriageYPosicion(leveTardio, List.of("ESPERANDO", "EN_CONSULTA")))
                .get().extracting(TurnoSalaEsperaProjection::getPosicion).isEqualTo(4);

        String token = login("medico5@saludoax.com", CLAVE_MEDICO);
        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "URGENTE", "tiempoEstimadoMin", 30))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmada").value(true))
                .andExpect(jsonPath("$.gravedad").value("URGENTE"))
                .andExpect(jsonPath("$.gravedadSugerida").value("LEVE"))
                .andExpect(jsonPath("$.tiempoSugeridoMin").value(15))
                .andExpect(jsonPath("$.confirmadaPorMedicoId").value(medicoId));

        String respuesta = mockMvc.perform(get("/api/medicos/" + medicoId + "/sala-espera")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode lista = leer(respuesta);
        assertThat(lista).hasSize(4);
        assertThat(lista.get(0).get("citaId").asLong()).isEqualTo(leveTardio);
        assertThat(lista.get(1).get("citaId").asLong()).isEqualTo(urgente);
        assertThat(lista.get(1).get("minutosEsperaEstimados").asInt()).isEqualTo(30);
        assertThat(lista.get(3).get("minutosEsperaEstimados").asInt()).isEqualTo(95);

        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "URGENTE", "tiempoEstimadoMin", 241))))
                .andExpect(status().isUnprocessableEntity());

        String otroMedico = login("medico1@saludoax.com", CLAVE_MEDICO);
        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(otroMedico))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "LEVE", "tiempoEstimadoMin", 10))))
                .andExpect(status().isForbidden());
    }
}
