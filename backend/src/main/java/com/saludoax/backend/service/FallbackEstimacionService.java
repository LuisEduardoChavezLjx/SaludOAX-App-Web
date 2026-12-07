package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.saludoax.backend.service.CriteriosTriaje.*;

@Service
public class FallbackEstimacionService implements IAEstimacionService {

    private static final Pattern ACENTOS = Pattern.compile("\\p{M}+");
    private static final Pattern MOTIVO_AZUL = Pattern.compile(String.join("|", PATRONES_MOTIVO_AZUL));

    private final Clock reloj;

    public FallbackEstimacionService(Clock reloj) {
        this.reloj = reloj;
    }

    @Override
    public EstimacionResultado estimar(Cita cita) {
        Gravedad gravedad = calcularGravedad(cita);
        return new EstimacionResultado(gravedad, gravedad.getDuracionMin(), OrigenEstimacion.RESPALDO);
    }

    Gravedad calcularGravedad(Cita cita) {
        Gravedad gravedad = gravedadPorSignos(cita.getPresionSistolica(), cita.getPresionDiastolica(), cita.getContextoSalud());
        return esEdadDeRiesgo(cita) ? gravedad.unNivelMasGrave() : gravedad;
    }

    private Gravedad gravedadPorSignos(Integer sistolica, Integer diastolica, String motivo) {
        if (mayorOIgual(sistolica, SISTOLICA_ROJO) || mayorOIgual(diastolica, DIASTOLICA_ROJO) || menor(sistolica, SISTOLICA_BAJA_ROJO)) {
            return Gravedad.ROJO;
        }
        if (mayorOIgual(sistolica, SISTOLICA_NARANJA) || mayorOIgual(diastolica, DIASTOLICA_NARANJA) || menor(sistolica, SISTOLICA_BAJA_NARANJA)) {
            return Gravedad.NARANJA;
        }
        if (mayorOIgual(sistolica, SISTOLICA_AMARILLO) || mayorOIgual(diastolica, DIASTOLICA_AMARILLO)) {
            return Gravedad.AMARILLO;
        }
        return esMotivoDeControlOTramite(motivo) ? Gravedad.AZUL : Gravedad.VERDE;
    }

    static boolean esMotivoDeControlOTramite(String motivo) {
        if (motivo == null || motivo.isBlank()) return false;
        String normalizado = ACENTOS.matcher(Normalizer.normalize(motivo, Normalizer.Form.NFD))
                .replaceAll("")
                .toLowerCase(Locale.ROOT);
        return MOTIVO_AZUL.matcher(normalizado).find();
    }

    private static boolean mayorOIgual(Integer valor, int umbral) {
        return valor != null && valor >= umbral;
    }

    private static boolean menor(Integer valor, int umbral) {
        return valor != null && valor < umbral;
    }

    private boolean esEdadDeRiesgo(Cita cita) {
        LocalDate fechaNacimiento = cita.getPaciente().getFechaNacimiento();
        if (fechaNacimiento == null) return false;
        return Period.between(fechaNacimiento, LocalDate.now(reloj)).getYears() >= EDAD_RIESGO;
    }
}
