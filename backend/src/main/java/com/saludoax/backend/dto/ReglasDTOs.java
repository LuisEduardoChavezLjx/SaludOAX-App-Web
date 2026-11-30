package com.saludoax.backend.dto;

import com.saludoax.backend.reglas.CompiladorReglas;
import com.saludoax.backend.reglas.vm.MaquinaVirtual;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTOs del motor de reglas de triage.
 */
public final class ReglasDTOs {

    private ReglasDTOs() {}

    /** Codigo fuente enviado desde el editor. */
    public record FuenteRequest(
            @NotBlank(message = "Escribe al menos una regla")
            @Size(max = 20000, message = "Las reglas no pueden pasar de 20000 caracteres")
            String fuente
    ) {}

    /** Reglas a probar y signos vitales de un paciente de ejemplo. Los vitales pueden ir vacios. */
    public record ProbarRequest(
            @NotBlank(message = "Escribe al menos una regla")
            @Size(max = 20000, message = "Las reglas no pueden pasar de 20000 caracteres")
            String fuente,
            Double edad,
            Double presionSistolica,
            Double presionDiastolica,
            Double peso
    ) {}

    /** Reglas que se usan actualmente en el calculo sin IA. */
    public record ReglasActivasDTO(
            String fuente,
            boolean porDefecto,
            LocalDateTime actualizadoEn,
            String actualizadoPor
    ) {}

    /** Resultado de compilar y ejecutar las reglas con un paciente de ejemplo. */
    public record PruebaDTO(
            CompiladorReglas.Resultado compilacion,
            MaquinaVirtual.Resultado ejecucion,
            Map<String, Double> contexto
    ) {}
}
