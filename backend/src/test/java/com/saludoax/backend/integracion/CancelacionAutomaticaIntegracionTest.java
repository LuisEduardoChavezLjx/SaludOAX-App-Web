package com.saludoax.backend.integracion;

import com.saludoax.backend.service.CitaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class CancelacionAutomaticaIntegracionTest extends IntegracionBase {

    @Autowired
    private CitaService citaService;

    @Autowired
    private Clock reloj;

    private Long insertarCita(Long medicoId, Long pacienteId, LocalDateTime fechaHora, String estado) {
        jdbc.update("INSERT INTO citas (paciente_id, medico_id, fecha_hora, estado) VALUES (?, ?, ?, ?)",
                pacienteId, medicoId, Timestamp.valueOf(fechaHora), estado);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void insertarTurno(Long citaId, String estado) {
        jdbc.update("INSERT INTO turnos_sala_espera (cita_id, estado) VALUES (?, ?)", citaId, estado);
    }

    private String estado(Long citaId) {
        return jdbc.queryForObject("SELECT estado FROM citas WHERE id = ?", String.class, citaId);
    }

    @Test
    void cancelaSoloCitasSinAtenderVencidasYLiberaElHorario() {
        Long medico = crearMedicoAislado("medico.vencidas@saludoax.com");
        Long paciente = idPaciente("paciente8@correo.com");
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);

        Long hace25h = insertarCita(medico, paciente, ahora.minusHours(25), "PENDIENTE");
        Long confirmadaHace26h = insertarCita(medico, paciente, ahora.minusHours(26), "CONFIRMADA");
        Long hace23h = insertarCita(medico, paciente, ahora.minusHours(23), "PENDIENTE");
        Long atendida = insertarCita(medico, paciente, ahora.minusHours(30), "ATENDIDA");
        Long enSala = insertarCita(medico, paciente, ahora.minusHours(31), "PENDIENTE");
        insertarTurno(enSala, "ESPERANDO");
        Long enConsulta = insertarCita(medico, paciente, ahora.minusHours(32), "CONFIRMADA");
        insertarTurno(enConsulta, "EN_CONSULTA");
        Long yaCancelada = insertarCita(medico, paciente, ahora.minusHours(40), "CANCELADA");

        int canceladas = citaService.cancelarCitasVencidas();

        assertThat(canceladas).isGreaterThanOrEqualTo(2);
        assertThat(estado(hace25h)).isEqualTo("CANCELADA");
        assertThat(estado(confirmadaHace26h)).isEqualTo("CANCELADA");
        assertThat(estado(hace23h)).isEqualTo("PENDIENTE");
        assertThat(estado(atendida)).isEqualTo("ATENDIDA");
        assertThat(estado(enSala)).isEqualTo("PENDIENTE");
        assertThat(estado(enConsulta)).isEqualTo("CONFIRMADA");
        assertThat(estado(yaCancelada)).isEqualTo("CANCELADA");
        assertThat(jdbc.queryForObject("SELECT motivo_cancelacion FROM citas WHERE id = ?", String.class, hace25h))
                .isEqualTo(CitaService.MOTIVO_CANCELACION_AUTOMATICA);
        assertThat(jdbc.queryForObject("SELECT cancelada_en FROM citas WHERE id = ?", Timestamp.class, hace25h))
                .isNotNull();
        assertThat(jdbc.queryForObject("SELECT motivo_cancelacion FROM citas WHERE id = ?", String.class, yaCancelada))
                .isNull();

        assertThat(citaService.cancelarCitasVencidas()).isZero();

        assertThatCode(() -> insertarCita(medico, paciente, ahora.minusHours(25), "PENDIENTE"))
                .doesNotThrowAnyException();
    }
}
