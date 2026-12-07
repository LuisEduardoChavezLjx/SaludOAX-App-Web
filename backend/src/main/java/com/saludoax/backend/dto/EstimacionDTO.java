package com.saludoax.backend.dto;

import java.time.LocalDateTime;

public class EstimacionDTO {

    private Long id;
    private Long citaId;
    private String gravedad;
    private Integer tiempoEstimadoMin;
    private String gravedadSugerida;
    private Integer tiempoSugeridoMin;
    private String origen;
    private boolean confirmada;
    private Long confirmadaPorMedicoId;
    private LocalDateTime confirmadaEn;
    private LocalDateTime creadoEn;

    public EstimacionDTO() {}

    public EstimacionDTO(Long id, Long citaId, String gravedad, Integer tiempoEstimadoMin,
                         String gravedadSugerida, Integer tiempoSugeridoMin, String origen,
                         boolean confirmada, Long confirmadaPorMedicoId, LocalDateTime confirmadaEn,
                         LocalDateTime creadoEn) {
        this.id = id;
        this.citaId = citaId;
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
        this.gravedadSugerida = gravedadSugerida;
        this.tiempoSugeridoMin = tiempoSugeridoMin;
        this.origen = origen;
        this.confirmada = confirmada;
        this.confirmadaPorMedicoId = confirmadaPorMedicoId;
        this.confirmadaEn = confirmadaEn;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public Long getCitaId() { return citaId; }
    public String getGravedad() { return gravedad; }
    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public String getGravedadSugerida() { return gravedadSugerida; }
    public Integer getTiempoSugeridoMin() { return tiempoSugeridoMin; }
    public String getOrigen() { return origen; }
    public boolean isConfirmada() { return confirmada; }
    public Long getConfirmadaPorMedicoId() { return confirmadaPorMedicoId; }
    public LocalDateTime getConfirmadaEn() { return confirmadaEn; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
