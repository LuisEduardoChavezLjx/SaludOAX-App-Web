package com.saludoax.backend.dto;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;

public class EstimacionResultado {

    private final Gravedad gravedad;
    private final Integer tiempoEstimadoMin;
    private final OrigenEstimacion origen;

    public EstimacionResultado(Gravedad gravedad, Integer tiempoEstimadoMin, OrigenEstimacion origen) {
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
        this.origen = origen;
    }

    public Gravedad getGravedad() { return gravedad; }
    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public OrigenEstimacion getOrigen() { return origen; }
}
