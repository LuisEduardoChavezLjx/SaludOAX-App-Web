package com.saludoax.backend.dto;

public class FranjaDisponibleDTO {

    private final String hora;
    private final boolean disponible;

    public FranjaDisponibleDTO(String hora, boolean disponible) {
        this.hora = hora;
        this.disponible = disponible;
    }

    public String getHora() { return hora; }
    public boolean isDisponible() { return disponible; }
}
