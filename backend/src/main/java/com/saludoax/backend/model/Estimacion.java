package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "estimaciones")
public class Estimacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cita_id", nullable = false, unique = true)
    private Cita cita;

    @Column(name = "tiempo_estimado_min", nullable = false)
    private Integer tiempoEstimadoMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Gravedad gravedad;

    @Enumerated(EnumType.STRING)
    @Column(name = "gravedad_sugerida", length = 20)
    private Gravedad gravedadSugerida;

    @Column(name = "tiempo_sugerido_min")
    private Integer tiempoSugeridoMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrigenEstimacion origen = OrigenEstimacion.RESPALDO;

    @Column(nullable = false)
    private Boolean confirmada = false;

    @Column(name = "confirmada_por_medico_id")
    private Long confirmadaPorMedicoId;

    @Column(name = "confirmada_en")
    private LocalDateTime confirmadaEn;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Estimacion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }

    public Gravedad getGravedad() { return gravedad; }
    public void setGravedad(Gravedad gravedad) { this.gravedad = gravedad; }

    public Gravedad getGravedadSugerida() { return gravedadSugerida; }
    public void setGravedadSugerida(Gravedad gravedadSugerida) { this.gravedadSugerida = gravedadSugerida; }

    public Integer getTiempoSugeridoMin() { return tiempoSugeridoMin; }
    public void setTiempoSugeridoMin(Integer tiempoSugeridoMin) { this.tiempoSugeridoMin = tiempoSugeridoMin; }

    public OrigenEstimacion getOrigen() { return origen; }
    public void setOrigen(OrigenEstimacion origen) { this.origen = origen; }

    public Boolean getConfirmada() { return confirmada; }
    public void setConfirmada(Boolean confirmada) { this.confirmada = confirmada; }

    public Long getConfirmadaPorMedicoId() { return confirmadaPorMedicoId; }
    public void setConfirmadaPorMedicoId(Long confirmadaPorMedicoId) { this.confirmadaPorMedicoId = confirmadaPorMedicoId; }

    public LocalDateTime getConfirmadaEn() { return confirmadaEn; }
    public void setConfirmadaEn(LocalDateTime confirmadaEn) { this.confirmadaEn = confirmadaEn; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
