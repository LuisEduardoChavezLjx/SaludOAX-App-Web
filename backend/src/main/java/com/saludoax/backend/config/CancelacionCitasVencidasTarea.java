package com.saludoax.backend.config;

import com.saludoax.backend.service.CitaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CancelacionCitasVencidasTarea {

    private static final Logger log = LoggerFactory.getLogger(CancelacionCitasVencidasTarea.class);

    private final CitaService citaService;

    public CancelacionCitasVencidasTarea(CitaService citaService) {
        this.citaService = citaService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        ejecutar();
    }

    @Scheduled(fixedDelayString = "${app.citas.cancelacion-automatica.intervalo:PT1H}",
            initialDelayString = "${app.citas.cancelacion-automatica.intervalo:PT1H}")
    public void ejecutar() {
        try {
            citaService.cancelarCitasVencidas();
        } catch (RuntimeException e) {
            log.error("Fallo la cancelacion automatica de citas vencidas", e);
        }
    }
}
