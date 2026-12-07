package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EstimacionValidadorClinico {

    public static final int TIEMPO_MINIMO_MIN = 1;
    public static final int TIEMPO_MAXIMO_MIN = 240;

    private static final Logger log = LoggerFactory.getLogger(EstimacionValidadorClinico.class);

    private final FallbackEstimacionService fallbackEstimacionService;

    public EstimacionValidadorClinico(FallbackEstimacionService fallbackEstimacionService) {
        this.fallbackEstimacionService = fallbackEstimacionService;
    }

    public EstimacionResultado validar(EstimacionResultado resultadoIA, Cita cita) {
        Integer tiempo = resultadoIA.getTiempoEstimadoMin();
        if (resultadoIA.getGravedad() == null || tiempo == null
                || tiempo < TIEMPO_MINIMO_MIN || tiempo > TIEMPO_MAXIMO_MIN) {
            log.warn("IA devolvio gravedad o tiempo invalidos ({}, {}) para la cita {}, se aplica el resultado determinista",
                    resultadoIA.getGravedad(), tiempo, cita.getId());
            return fallbackEstimacionService.estimar(cita);
        }
        Gravedad porReglas = fallbackEstimacionService.calcularGravedad(cita);
        if (resultadoIA.getGravedad().nivelesMenosGraveQue(porReglas) > CriteriosTriaje.MAXIMO_NIVELES_IA_MENOS_GRAVE) {
            log.warn("IA subestimo la gravedad (devolvio {}, las reglas fijas indican {}) para la cita {}, " +
                            "prevalece el nivel de las reglas con origen RESPALDO",
                    resultadoIA.getGravedad(), porReglas, cita.getId());
            return new EstimacionResultado(porReglas, porReglas.getDuracionMin(), OrigenEstimacion.RESPALDO);
        }
        return resultadoIA;
    }
}
