package com.saludoax.backend.integracion;

import com.saludoax.backend.config.LimpiezaTokensTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RestriccionesIntegracionTest extends IntegracionBase {

    @Autowired
    private LimpiezaTokensTarea limpiezaTokensTarea;

    private Long insertarCita(Long medicoId, Long pacienteId, String fechaHora) {
        jdbc.update("INSERT INTO citas (paciente_id, medico_id, fecha_hora, estado) VALUES (?, ?, ?, 'PENDIENTE')",
                pacienteId, medicoId, fechaHora);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void flywayAplicoTodasLasMigraciones() {
        assertThat(jdbc.queryForObject("SELECT MAX(CAST(version AS UNSIGNED)) FROM flyway_schema_history WHERE success = 1",
                Integer.class)).isEqualTo(14);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.statistics "
                + "WHERE table_schema = DATABASE() AND index_name = 'idx_usuarios_email'", Integer.class)).isZero();
    }

    @Test
    void uniqueDeHorarioActivoRechazaDuplicadoYPermiteTrasCancelar() {
        Long medico = idMedico("medico2@saludoax.com");
        Long primera = insertarCita(medico, idPaciente("paciente1@correo.com"), "2032-03-01 13:00:00");

        assertThatThrownBy(() -> insertarCita(medico, idPaciente("paciente2@correo.com"), "2032-03-01 13:00:00"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_citas_medico_horario_activo");

        jdbc.update("UPDATE citas SET estado = 'CANCELADA' WHERE id = ?", primera);
        assertThat(jdbc.queryForObject("SELECT fecha_hora_activa FROM citas WHERE id = ?", Object.class, primera)).isNull();

        assertThatCode(() -> insertarCita(medico, idPaciente("paciente2@correo.com"), "2032-03-01 13:00:00"))
                .doesNotThrowAnyException();
    }

    @Test
    void checksDeHorarioMedico() {
        Long medico = idMedico("medico3@saludoax.com");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'FERIADO', '08:00', '10:00')",
                medico)).isInstanceOf(DataAccessException.class).hasMessageContaining("chk_horarios_dia_semana");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'LUNES', '10:00', '10:00')",
                medico)).isInstanceOf(DataAccessException.class).hasMessageContaining("chk_horarios_rango");
        assertThatCode(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'SABADO', '09:00', '12:00')",
                medico)).doesNotThrowAnyException();
    }

    @Test
    void checksDeEstimaciones() {
        Long medico = idMedico("medico3@saludoax.com");
        Long paciente = idPaciente("paciente6@correo.com");
        Long c1 = insertarCita(medico, paciente, "2032-04-05 10:00:00");
        Long c2 = insertarCita(medico, paciente, "2032-04-05 10:30:00");
        Long c3 = insertarCita(medico, paciente, "2032-04-05 11:00:00");
        Long c4 = insertarCita(medico, paciente, "2032-04-05 11:30:00");
        String sql = "INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, origen) VALUES (?, ?, ?, ?, ?)";

        assertThatThrownBy(() -> jdbc.update(sql, c1, 0, "VERDE", "VERDE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_tiempo");
        assertThatThrownBy(() -> jdbc.update(sql, c1, 241, "VERDE", "VERDE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_tiempo");
        assertThatThrownBy(() -> jdbc.update(sql, c2, 20, "VERDE", "VERDE", "MANUAL"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_origen");
        assertThatThrownBy(() -> jdbc.update(sql, c3, 20, "VERDE", "GRAVE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_gravedad_sugerida");
        assertThatCode(() -> jdbc.update(sql, c4, 240, "NARANJA", "NARANJA", "RESPALDO")).doesNotThrowAnyException();
        assertThat(jdbc.queryForObject("SELECT confirmada FROM estimaciones WHERE cita_id = ?", Integer.class, c4)).isZero();
        assertThatThrownBy(() -> jdbc.update(
                "UPDATE estimaciones SET confirmada_por_medico_id = 999999 WHERE cita_id = ?", c4))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cedulaUnicaPermiteVariosNulos() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM medicos WHERE cedula IS NULL", Integer.class))
                .isGreaterThan(1);
        jdbc.update("UPDATE medicos SET cedula = 'CED-UNICA-1' WHERE id = ?", idMedico("medico4@saludoax.com"));

        assertThatThrownBy(() -> jdbc.update("UPDATE medicos SET cedula = 'CED-UNICA-1' WHERE id = ?",
                idMedico("medico5@saludoax.com")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_medicos_cedula");
    }

    @Test
    void limpiezaProgramadaBorraSoloTokensExpirados() {
        Long usuario = jdbc.queryForObject("SELECT id FROM usuarios WHERE email = 'paciente7@correo.com'", Long.class);
        java.time.LocalDateTime vencido = java.time.LocalDateTime.now().minusHours(1);
        java.time.LocalDateTime vigente = java.time.LocalDateTime.now().plusHours(1);
        jdbc.update("INSERT INTO token_blacklist (usuario_id, token_jti, fecha_expiracion) VALUES (?, ?, ?)",
                usuario, "00000000-0000-0000-0000-000000000001", vencido);
        jdbc.update("INSERT INTO token_blacklist (usuario_id, token_jti, fecha_expiracion) VALUES (?, ?, ?)",
                usuario, "00000000-0000-0000-0000-000000000002", vigente);
        jdbc.update("INSERT INTO password_reset_token (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)",
                usuario, "a".repeat(64), vencido);
        jdbc.update("INSERT INTO password_reset_token (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)",
                usuario, "b".repeat(64), vigente);

        limpiezaTokensTarea.limpiarExpirados();

        assertThat(jdbc.queryForList("SELECT token_jti FROM token_blacklist WHERE usuario_id = ?", String.class, usuario))
                .containsExactly("00000000-0000-0000-0000-000000000002");
        assertThat(jdbc.queryForList("SELECT token_hash FROM password_reset_token WHERE usuario_id = ?", String.class, usuario))
                .containsExactly("b".repeat(64));
    }
}
