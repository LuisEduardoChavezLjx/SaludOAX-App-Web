package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Version guardada de las reglas de triage (codigo fuente del motor de reglas).
 */
@Entity
@Table(name = "reglas_triage")
public class ReglaTriage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_fuente", nullable = false, columnDefinition = "TEXT")
    private String codigoFuente;

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(name = "creado_por", nullable = false, length = 150)
    private String creadoPor;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public ReglaTriage() {}

    public ReglaTriage(String codigoFuente, String creadoPor) {
        this.codigoFuente = codigoFuente;
        this.creadoPor = creadoPor;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigoFuente() { return codigoFuente; }
    public void setCodigoFuente(String codigoFuente) { this.codigoFuente = codigoFuente; }

    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }

    public String getCreadoPor() { return creadoPor; }
    public void setCreadoPor(String creadoPor) { this.creadoPor = creadoPor; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
