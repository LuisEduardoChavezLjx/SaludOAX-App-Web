package com.saludoax.backend.service;

import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

final class DatosPrueba {

    static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    static final Clock RELOJ = Clock.fixed(Instant.parse("2030-01-07T22:25:00Z"), ZONA);

    private DatosPrueba() {}

    static Cita citaConVitales(Integer sistolica, Integer diastolica, Integer edad) {
        return citaConVitales(sistolica, diastolica, edad, null);
    }

    static Cita citaConVitales(Integer sistolica, Integer diastolica, Integer edad, String motivo) {
        Paciente paciente = new Paciente();
        paciente.setId(1L);
        paciente.setNombre("Paciente prueba");
        if (edad != null) {
            paciente.setFechaNacimiento(LocalDate.now(RELOJ).minusYears(edad));
        }
        Cita cita = new Cita();
        cita.setId(10L);
        cita.setPaciente(paciente);
        cita.setMedico(medico(1L, true, true));
        cita.setPresionSistolica(sistolica);
        cita.setPresionDiastolica(diastolica);
        cita.setContextoSalud(motivo);
        cita.setEstado(EstadoCita.PENDIENTE);
        return cita;
    }

    static Medico medico(Long id, boolean usuarioActivo, boolean disponible) {
        Usuario usuario = new Usuario();
        usuario.setId(100L + id);
        usuario.setEmail("medico" + id + "@saludoax.com");
        usuario.setActivo(usuarioActivo);
        Medico medico = new Medico();
        medico.setId(id);
        medico.setNombre("Medico " + id);
        medico.setUsuario(usuario);
        medico.setDisponible(disponible);
        return medico;
    }
}
