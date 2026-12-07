package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.MedicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EstimacionDatosServiceTest {

    private EstimacionRepository estimacionRepository;
    private MedicoRepository medicoRepository;
    private SalaEsperaService salaEsperaService;
    private EstimacionDatosService servicio;
    private Cita cita;
    private Estimacion existente;

    @BeforeEach
    void preparar() {
        estimacionRepository = mock(EstimacionRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        salaEsperaService = mock(SalaEsperaService.class);
        servicio = new EstimacionDatosService(mock(CitaRepository.class), estimacionRepository,
                medicoRepository, salaEsperaService, DatosPrueba.RELOJ);
        cita = DatosPrueba.citaConVitales(150, 90, 40);
        existente = new Estimacion();
        existente.setCita(cita);
        existente.setGravedad(Gravedad.AMARILLO);
        existente.setTiempoEstimadoMin(25);
        existente.setGravedadSugerida(Gravedad.AMARILLO);
        existente.setTiempoSugeridoMin(25);
        existente.setOrigen(OrigenEstimacion.RESPALDO);
    }

    @Test
    void confirmarCorrigeValoresFinalesYConservaSugeridos() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));
        when(medicoRepository.findByUsuarioEmail("medico1@saludoax.com"))
                .thenReturn(Optional.of(DatosPrueba.medico(1L, true, true)));

        Estimacion resultado = servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.NARANJA, 60), "medico1@saludoax.com");

        assertThat(resultado.getGravedad()).isEqualTo(Gravedad.NARANJA);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(60);
        assertThat(resultado.getGravedadSugerida()).isEqualTo(Gravedad.AMARILLO);
        assertThat(resultado.getTiempoSugeridoMin()).isEqualTo(25);
        assertThat(resultado.getConfirmada()).isTrue();
        assertThat(resultado.getConfirmadaPorMedicoId()).isEqualTo(1L);
        assertThat(resultado.getConfirmadaEn()).isNotNull();
        verify(estimacionRepository).save(existente);
    }

    @Test
    void confirmarPorAdminNoRegistraMedico() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));
        when(medicoRepository.findByUsuarioEmail("admin@saludoax.com")).thenReturn(Optional.empty());

        Estimacion resultado = servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.VERDE, 10), "admin@saludoax.com");

        assertThat(resultado.getConfirmada()).isTrue();
        assertThat(resultado.getConfirmadaPorMedicoId()).isNull();
    }

    @Test
    void confirmarSinEstimacionFalla() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.VERDE, 10), "medico1@saludoax.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recalcularReiniciaLaConfirmacion() {
        existente.setConfirmada(true);
        existente.setConfirmadaPorMedicoId(1L);
        existente.setConfirmadaEn(LocalDateTime.now());
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));

        Estimacion resultado = servicio.guardarResultado(10L, cita,
                new EstimacionResultado(Gravedad.NARANJA, 40, OrigenEstimacion.IA));

        assertThat(resultado.getConfirmada()).isFalse();
        assertThat(resultado.getConfirmadaPorMedicoId()).isNull();
        assertThat(resultado.getConfirmadaEn()).isNull();
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.IA);
        assertThat(resultado.getGravedadSugerida()).isEqualTo(Gravedad.NARANJA);
        verify(salaEsperaService).registrarLlegada(cita);
    }
}
