package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionDTO;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EstimacionServiceTest {

    private EstimacionDatosService datosService;
    private GroqEstimacionService groq;
    private EstimacionService servicio;
    private Cita cita;

    @BeforeEach
    void preparar() {
        datosService = mock(EstimacionDatosService.class);
        groq = mock(GroqEstimacionService.class);
        FallbackEstimacionService respaldo = new FallbackEstimacionService(DatosPrueba.RELOJ);
        servicio = new EstimacionService(datosService, groq, respaldo, new EstimacionValidadorClinico(respaldo));
        cita = DatosPrueba.citaConVitales(190, 125, 40);
        when(datosService.obtenerCitaConPaciente(10L)).thenReturn(cita);
        when(datosService.guardarResultado(eq(10L), eq(cita), any())).thenAnswer(inv -> {
            EstimacionResultado r = inv.getArgument(2);
            Estimacion e = new Estimacion();
            e.setId(1L);
            e.setCita(cita);
            e.setGravedad(r.getGravedad());
            e.setTiempoEstimadoMin(r.getTiempoEstimadoMin());
            e.setGravedadSugerida(r.getGravedad());
            e.setTiempoSugeridoMin(r.getTiempoEstimadoMin());
            e.setOrigen(r.getOrigen());
            return e;
        });
    }

    @Test
    void iaCaidaUsaRespaldoConOrigenRespaldo() {
        when(groq.estimar(cita)).thenThrow(new ResourceAccessException("timeout"));

        EstimacionDTO dto = servicio.estimar(10L);

        ArgumentCaptor<EstimacionResultado> captor = ArgumentCaptor.forClass(EstimacionResultado.class);
        verify(datosService).guardarResultado(eq(10L), eq(cita), captor.capture());
        assertThat(captor.getValue().getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
        assertThat(dto.getOrigen()).isEqualTo("RESPALDO");
        assertThat(dto.getGravedad()).isEqualTo("NARANJA");
        assertThat(dto.getTiempoEstimadoMin()).isEqualTo(40);
    }

    @Test
    void respuestaIlegibleDeIaUsaRespaldo() {
        when(groq.estimar(cita)).thenThrow(new IllegalStateException("json invalido"));

        assertThat(servicio.estimar(10L).getOrigen()).isEqualTo("RESPALDO");
    }

    @Test
    void respuestaAceptadaDeIaConservaOrigenIa() {
        when(groq.estimar(cita)).thenReturn(new EstimacionResultado(Gravedad.NARANJA, 50, OrigenEstimacion.IA));

        EstimacionDTO dto = servicio.estimar(10L);

        assertThat(dto.getOrigen()).isEqualTo("IA");
        assertThat(dto.getTiempoEstimadoMin()).isEqualTo(50);
        assertThat(dto.getGravedadSugerida()).isEqualTo("NARANJA");
    }

    @Test
    void noEstimaCitasCanceladas() {
        cita.setEstado(EstadoCita.CANCELADA);

        assertThatThrownBy(() -> servicio.estimar(10L)).isInstanceOf(ConflictoException.class);
        verify(datosService, never()).guardarResultado(any(), any(), any());
    }

    @Test
    void confirmarDevuelveValoresFinalesYSugeridos() {
        Estimacion confirmada = new Estimacion();
        confirmada.setId(1L);
        confirmada.setCita(cita);
        confirmada.setGravedad(Gravedad.AMARILLO);
        confirmada.setTiempoEstimadoMin(35);
        confirmada.setGravedadSugerida(Gravedad.NARANJA);
        confirmada.setTiempoSugeridoMin(40);
        confirmada.setOrigen(OrigenEstimacion.RESPALDO);
        confirmada.setConfirmada(true);
        ConfirmacionEstimacionRequest req = new ConfirmacionEstimacionRequest(Gravedad.AMARILLO, 35);
        when(datosService.confirmar(10L, req, "medico1@saludoax.com")).thenReturn(confirmada);

        EstimacionDTO dto = servicio.confirmar(10L, req, "medico1@saludoax.com");

        assertThat(dto.isConfirmada()).isTrue();
        assertThat(dto.getGravedad()).isEqualTo("AMARILLO");
        assertThat(dto.getGravedadSugerida()).isEqualTo("NARANJA");
        assertThat(dto.getTiempoSugeridoMin()).isEqualTo(40);
    }
}
