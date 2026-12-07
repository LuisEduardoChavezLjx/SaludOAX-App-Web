package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class EstimacionValidadorClinicoTest {

    private final EstimacionValidadorClinico validador =
            new EstimacionValidadorClinico(new FallbackEstimacionService(DatosPrueba.RELOJ));

    private final Cita citaAmarilla = DatosPrueba.citaConVitales(150, 85, 30);

    private static EstimacionResultado ia(Gravedad gravedad, int minutos) {
        return new EstimacionResultado(gravedad, minutos, OrigenEstimacion.IA);
    }

    @ParameterizedTest(name = "reglas {0}/{1} e IA {2} se acepta")
    @CsvSource({
            "150, 85, AMARILLO",
            "150, 85, VERDE",
            "150, 85, NARANJA",
            "150, 85, ROJO",
            "120, 80, AZUL",
            "210, 100, NARANJA"
    })
    void aceptaIaIgualMasGraveOUnNivelMenosGrave(int sistolica, int diastolica, Gravedad propuesta) {
        EstimacionResultado resultadoIA = ia(propuesta, 30);

        assertThat(validador.validar(resultadoIA, DatosPrueba.citaConVitales(sistolica, diastolica, 30)))
                .isSameAs(resultadoIA);
    }

    @ParameterizedTest(name = "reglas {0}/{1} = {3} e IA {2} se rechaza")
    @CsvSource({
            "150, 85, AZUL, AMARILLO, 25",
            "210, 100, AMARILLO, ROJO, 40",
            "210, 100, AZUL, ROJO, 40",
            "185, 100, VERDE, NARANJA, 40"
    })
    void rechazaIaMasDeUnNivelMenosGrave(int sistolica, int diastolica, Gravedad propuesta,
                                         Gravedad esperada, int minutos) {
        EstimacionResultado resultado = validador.validar(ia(propuesta, 12),
                DatosPrueba.citaConVitales(sistolica, diastolica, 30));

        assertThat(resultado.getGravedad()).isEqualTo(esperada);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(minutos);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }

    @Test
    void descartaIaConTiempoMenorAUnMinuto() {
        EstimacionResultado resultado = validador.validar(ia(Gravedad.NARANJA, 0), citaAmarilla);

        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
        assertThat(resultado.getGravedad()).isEqualTo(Gravedad.AMARILLO);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(25);
    }

    @Test
    void descartaIaConTiempoMayorA240() {
        assertThat(validador.validar(ia(Gravedad.NARANJA, 241), citaAmarilla).getOrigen())
                .isEqualTo(OrigenEstimacion.RESPALDO);
    }

    @Test
    void descartaIaSinGravedad() {
        assertThat(validador.validar(new EstimacionResultado(null, 20, OrigenEstimacion.IA), citaAmarilla).getOrigen())
                .isEqualTo(OrigenEstimacion.RESPALDO);
    }
}
