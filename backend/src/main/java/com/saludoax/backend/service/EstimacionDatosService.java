package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.MedicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class EstimacionDatosService {

    private final CitaRepository citaRepository;
    private final EstimacionRepository estimacionRepository;
    private final MedicoRepository medicoRepository;
    private final SalaEsperaService salaEsperaService;
    private final Clock reloj;

    public EstimacionDatosService(CitaRepository citaRepository, EstimacionRepository estimacionRepository,
                                  MedicoRepository medicoRepository, SalaEsperaService salaEsperaService,
                                  Clock reloj) {
        this.citaRepository = citaRepository;
        this.estimacionRepository = estimacionRepository;
        this.medicoRepository = medicoRepository;
        this.salaEsperaService = salaEsperaService;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public Cita obtenerCitaConPaciente(Long citaId) {
        return citaRepository.findByIdConPaciente(citaId)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
    }

    @Transactional(readOnly = true)
    public Estimacion obtenerEstimacionPorCita(Long citaId) {
        return estimacionRepository.findByCitaId(citaId)
                .orElseThrow(() -> new IllegalArgumentException("Esta cita no tiene estimacion todavia"));
    }

    @Transactional
    public Estimacion guardarResultado(Long citaId, Cita cita, EstimacionResultado resultado) {
        Estimacion estimacion = estimacionRepository.findByCitaId(citaId).orElseGet(Estimacion::new);
        estimacion.setCita(cita);
        estimacion.setGravedad(resultado.getGravedad());
        estimacion.setTiempoEstimadoMin(resultado.getTiempoEstimadoMin());
        estimacion.setGravedadSugerida(resultado.getGravedad());
        estimacion.setTiempoSugeridoMin(resultado.getTiempoEstimadoMin());
        estimacion.setOrigen(resultado.getOrigen());
        estimacion.setConfirmada(false);
        estimacion.setConfirmadaPorMedicoId(null);
        estimacion.setConfirmadaEn(null);
        estimacionRepository.save(estimacion);
        salaEsperaService.registrarLlegada(cita);
        return estimacion;
    }

    @Transactional
    public Estimacion confirmar(Long citaId, ConfirmacionEstimacionRequest request, String emailAutenticado) {
        Estimacion estimacion = obtenerEstimacionPorCita(citaId);
        estimacion.setGravedad(request.getGravedad());
        estimacion.setTiempoEstimadoMin(request.getTiempoEstimadoMin());
        estimacion.setConfirmada(true);
        estimacion.setConfirmadaPorMedicoId(medicoRepository.findByUsuarioEmail(emailAutenticado)
                .map(m -> m.getId())
                .orElse(null));
        estimacion.setConfirmadaEn(LocalDateTime.now(reloj));
        estimacionRepository.save(estimacion);
        return estimacion;
    }
}
