package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstimacionValidadorClinicoTest {

    private final EstimacionValidadorClinico validador =
            new EstimacionValidadorClinico(new FallbackEstimacionService());

    private final Cita citaModerada = DatosPrueba.citaConVitales(150, 85, 30);

    @Test
    void descartaIaQueSubestimaLaGravedad() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.LEVE, 10, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado.getGravedad()).isEqualTo(Gravedad.MODERADA);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(25);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }

    @Test
    void aceptaIaQueIgualaLaGravedadMinima() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.MODERADA, 30, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado).isSameAs(ia);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.IA);
    }

    @Test
    void aceptaIaQueSuperaLaGravedadMinima() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 45, OrigenEstimacion.IA);

        assertThat(validador.validar(ia, citaModerada)).isSameAs(ia);
    }

    @Test
    void descartaIaConTiempoMenorAUnMinuto() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 0, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(25);
    }

    @Test
    void descartaIaConTiempoMayorA240() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 241, OrigenEstimacion.IA);

        assertThat(validador.validar(ia, citaModerada).getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }
}
