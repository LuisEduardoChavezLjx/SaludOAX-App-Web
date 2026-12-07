package com.saludoax.backend.dto;

import com.saludoax.backend.model.Gravedad;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ConfirmacionEstimacionRequest {

    @NotNull(message = "La gravedad es obligatoria")
    private Gravedad gravedad;

    @NotNull(message = "El tiempo estimado es obligatorio")
    @Min(value = 1, message = "El tiempo estimado debe estar entre 1 y 240 minutos")
    @Max(value = 240, message = "El tiempo estimado debe estar entre 1 y 240 minutos")
    private Integer tiempoEstimadoMin;

    public ConfirmacionEstimacionRequest() {}

    public ConfirmacionEstimacionRequest(Gravedad gravedad, Integer tiempoEstimadoMin) {
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
    }

    public Gravedad getGravedad() { return gravedad; }
    public void setGravedad(Gravedad gravedad) { this.gravedad = gravedad; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }
}
