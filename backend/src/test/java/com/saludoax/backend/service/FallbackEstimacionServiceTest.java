package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackEstimacionServiceTest {

    private final FallbackEstimacionService servicio = new FallbackEstimacionService(DatosPrueba.RELOJ);

    @ParameterizedTest(name = "{0}: {1}/{2} a {3} anios, motivo {4} -> {5} {6} min")
    @CsvSource(nullValues = "NULO", value = {
            "normal adulto joven,                 120, 80,  30, NULO, VERDE, 15",
            "limite 139/89 normal,                139, 89,  30, NULO, VERDE, 15",
            "sistolica 140,                       140, 80,  30, NULO, AMARILLO, 25",
            "diastolica 90,                       120, 90,  30, NULO, AMARILLO, 25",
            "limite 179/119 amarillo,             179, 119, 30, NULO, AMARILLO, 25",
            "sistolica 180,                       180, 100, 30, NULO, NARANJA, 40",
            "diastolica 120,                      120, 120, 30, NULO, NARANJA, 40",
            "limite 199/129 naranja,              199, 129, 30, NULO, NARANJA, 40",
            "sistolica 200,                       200, 100, 30, NULO, ROJO, 40",
            "diastolica 130,                      150, 130, 30, NULO, ROJO, 40",
            "sistolica 90 no es baja,             90,  60,  30, NULO, VERDE, 15",
            "sistolica 89 baja naranja,           89,  60,  30, NULO, NARANJA, 40",
            "sistolica 80 sigue naranja,          80,  50,  30, NULO, NARANJA, 40",
            "sistolica 79 baja roja,              79,  50,  30, NULO, ROJO, 40",
            "solo diastolica 95,                  NULO, 95, 30, NULO, AMARILLO, 25",
            "sin vitales,                         NULO, NULO, 30, NULO, VERDE, 15",
            "sin vitales ni edad,                 NULO, NULO, NULO, NULO, VERDE, 15",
            "edad 64 no sube,                     120, 80,  64, NULO, VERDE, 15",
            "edad 65 sube VERDE a AMARILLO,       120, 80,  65, NULO, AMARILLO, 25",
            "edad 70 sube AMARILLO a NARANJA,     150, 95,  70, NULO, NARANJA, 40",
            "edad 70 sube NARANJA a ROJO,         185, 100, 70, NULO, ROJO, 40",
            "edad 80 con ROJO se queda en ROJO,   210, 135, 80, NULO, ROJO, 40",
            "sin vitales y edad 70,               NULO, NULO, 70, NULO, AMARILLO, 25",
            "control es azul,                     120, 80,  30, Consulta de control, AZUL, 10",
            "resurtido de receta es azul,         NULO, NULO, 40, Resurtido de receta, AZUL, 10",
            "tramite con acento es azul,          118, 76,  30, Trámite de constancia, AZUL, 10",
            "control con presion alta no es azul, 150, 95,  30, Control de presion, AMARILLO, 25",
            "control a los 70 sube a verde,       120, 80,  70, Control, VERDE, 15",
            "dolor sin alarma es verde,           120, 80,  30, Dolor de cabeza, VERDE, 15",
            "controlar no es control,             120, 80,  30, No puedo controlar la tos, VERDE, 15"
    })
    void calculaGravedadYDuracion(String escenario, Integer sistolica, Integer diastolica, Integer edad,
                                  String motivo, Gravedad esperada, int minutosEsperados) {
        EstimacionResultado resultado = servicio.estimar(DatosPrueba.citaConVitales(sistolica, diastolica, edad, motivo));

        assertThat(resultado.getGravedad()).isEqualTo(esperada);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(minutosEsperados);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }

    @Test
    void duracionesDeLaTablaDeTriaje() {
        assertThat(Gravedad.ROJO.getDuracionMin()).isEqualTo(40);
        assertThat(Gravedad.NARANJA.getDuracionMin()).isEqualTo(40);
        assertThat(Gravedad.AMARILLO.getDuracionMin()).isEqualTo(25);
        assertThat(Gravedad.VERDE.getDuracionMin()).isEqualTo(15);
        assertThat(Gravedad.AZUL.getDuracionMin()).isEqualTo(10);
        assertThat(Gravedad.values()).extracting(Gravedad::getNivel).containsExactly(1, 2, 3, 4, 5);
    }
}
