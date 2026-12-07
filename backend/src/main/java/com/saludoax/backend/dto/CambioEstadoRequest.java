package com.saludoax.backend.dto;

import com.saludoax.backend.model.EstadoCita;
import jakarta.validation.constraints.NotNull;

public class CambioEstadoRequest {

    @NotNull(message = "El estado es obligatorio")
    private EstadoCita estado;

    public CambioEstadoRequest() {}

    public CambioEstadoRequest(EstadoCita estado) {
        this.estado = estado;
    }

    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }
}
