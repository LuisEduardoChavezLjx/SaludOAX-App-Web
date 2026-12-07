package com.saludoax.backend.service;

import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.TurnoSalaEspera;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaEsperaServiceTest {

    private TurnoSalaEsperaRepository repositorio;
    private SalaEsperaService servicio;
    private Cita cita;

    @BeforeEach
    void preparar() {
        repositorio = mock(TurnoSalaEsperaRepository.class);
        servicio = new SalaEsperaService(repositorio);
        cita = DatosPrueba.citaConVitales(120, 80, 30);
    }

    private TurnoSalaEspera turno(EstadoTurno estado) {
        TurnoSalaEspera turno = new TurnoSalaEspera();
        turno.setId(3L);
        turno.setCita(cita);
        turno.setEstado(estado);
        when(repositorio.findByCitaId(10L)).thenReturn(Optional.of(turno));
        return turno;
    }

    @Test
    void iniciaTurnoEnEspera() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);

        servicio.iniciar(10L);

        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.EN_CONSULTA);
    }

    @Test
    void noIniciaTurnoYaEnConsulta() {
        turno(EstadoTurno.EN_CONSULTA);

        assertThatThrownBy(() -> servicio.iniciar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El turno no esta en espera");
    }

    @Test
    void noIniciaTurnoFinalizado() {
        turno(EstadoTurno.FINALIZADO);

        assertThatThrownBy(() -> servicio.iniciar(10L)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void soloUnaConsultaEnCursoPorMedico() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);
        when(repositorio.existsByCitaMedicoIdAndEstado(1L, EstadoTurno.EN_CONSULTA)).thenReturn(true);

        assertThatThrownBy(() -> servicio.iniciar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El medico ya tiene una consulta en curso");
        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.ESPERANDO);
    }

    @Test
    void finalizaConsultaYMarcaCitaAtendida() {
        TurnoSalaEspera turno = turno(EstadoTurno.EN_CONSULTA);

        servicio.finalizar(10L);

        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.FINALIZADO);
        assertThat(cita.getEstado()).isEqualTo(EstadoCita.ATENDIDA);
    }

    @Test
    void noFinalizaTurnoEnEspera() {
        turno(EstadoTurno.ESPERANDO);

        assertThatThrownBy(() -> servicio.finalizar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El turno no esta en consulta");
    }

    @Test
    void noFinalizaTurnoYaFinalizado() {
        turno(EstadoTurno.FINALIZADO);

        assertThatThrownBy(() -> servicio.finalizar(10L)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void turnoInexistenteDevuelveError() {
        when(repositorio.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciar(10L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void retiraSoloTurnosEnEspera() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);

        servicio.retirarTurnoEnEspera(10L);

        verify(repositorio).delete(turno);
    }

    @Test
    void noRetiraTurnoEnConsulta() {
        turno(EstadoTurno.EN_CONSULTA);

        servicio.retirarTurnoEnEspera(10L);

        verify(repositorio, never()).delete(any());
    }
}
