package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackEstimacionServiceTest {

    private final FallbackEstimacionService servicio = new FallbackEstimacionService();

    @ParameterizedTest(name = "{0}: {1}/{2} a {3} anios -> {4} {5} min")
    @CsvSource(nullValues = "NULO", value = {
            "normal adulto joven,                 120, 80, 30, LEVE, 15",
            "sistolica 140,                       140, 80, 30, MODERADA, 25",
            "diastolica 90,                       120, 90, 30, MODERADA, 25",
            "sistolica 85 hipotension,            85, 60, 30, MODERADA, 25",
            "sistolica 180 crisis,                180, 100, 30, URGENTE, 40",
            "diastolica 120 crisis,               120, 120, 30, URGENTE, 40",
            "limite 179/119 sin crisis,           179, 119, 30, MODERADA, 25",
            "limite 139/89 normal,                139, 89, 30, LEVE, 15",
            "sistolica 90 no es hipotension,      90, 60, 30, LEVE, 15",
            "sistolica 89 hipotension,            89, 60, 30, MODERADA, 25",
            "edad 65 sube LEVE a MODERADA,        120, 80, 65, MODERADA, 25",
            "edad 64 no sube,                     120, 80, 64, LEVE, 15",
            "edad 70 sube MODERADA a URGENTE,     150, 95, 70, URGENTE, 40",
            "edad 80 con crisis sigue URGENTE,    190, 130, 80, URGENTE, 40",
            "sin vitales,                         NULO, NULO, 30, LEVE, 15",
            "sin vitales ni edad,                 NULO, NULO, NULO, LEVE, 15",
            "sin vitales y edad 70,               NULO, NULO, 70, MODERADA, 25",
            "solo diastolica 95,                  NULO, 95, 30, MODERADA, 25"
    })
    void calculaGravedadYDuracion(String escenario, Integer sistolica, Integer diastolica, Integer edad,
                                  Gravedad esperada, int minutosEsperados) {
        EstimacionResultado resultado = servicio.estimar(DatosPrueba.citaConVitales(sistolica, diastolica, edad));

        assertThat(resultado.getGravedad()).isEqualTo(esperada);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(minutosEsperados);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }
}
