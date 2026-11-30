package com.saludoax.backend.service;

import com.saludoax.backend.dto.ReglasDTOs.ProbarRequest;
import com.saludoax.backend.dto.ReglasDTOs.PruebaDTO;
import com.saludoax.backend.dto.ReglasDTOs.ReglasActivasDTO;
import com.saludoax.backend.exception.ReglasInvalidasException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.ReglaTriage;
import com.saludoax.backend.reglas.CompiladorReglas;
import com.saludoax.backend.reglas.ReglasPorDefecto;
import com.saludoax.backend.reglas.intermedio.Instruccion;
import com.saludoax.backend.reglas.semantico.TablaSimbolos;
import com.saludoax.backend.reglas.vm.MaquinaVirtual;
import com.saludoax.backend.repository.ReglaTriageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Conecta el motor de reglas con la aplicacion: guarda las reglas en la base,
 * mantiene compilado el programa activo y lo ejecuta para calcular la gravedad
 * de una cita cuando la IA no esta disponible.
 */
@Service
public class MotorReglasService {

    private static final Logger log = LoggerFactory.getLogger(MotorReglasService.class);

    private final ReglaTriageRepository reglaTriageRepository;
    private final CompiladorReglas compilador = new CompiladorReglas();
    private final MaquinaVirtual maquinaVirtual = new MaquinaVirtual(new TablaSimbolos());

    /** Codigo optimizado de las reglas activas; se invalida al guardar. */
    private volatile List<Instruccion> programaActivo;

    public MotorReglasService(ReglaTriageRepository reglaTriageRepository) {
        this.reglaTriageRepository = reglaTriageRepository;
    }

    // ---------------------------------------------------------------- administracion

    public ReglasActivasDTO obtenerActivas() {
        return reglaTriageRepository.findFirstByActivaTrueOrderByIdDesc()
                .map(r -> new ReglasActivasDTO(r.getCodigoFuente(), false, r.getCreadoEn(), r.getCreadoPor()))
                .orElseGet(() -> new ReglasActivasDTO(ReglasPorDefecto.FUENTE, true, null, null));
    }

    public CompiladorReglas.Resultado compilar(String fuente) {
        return compilador.compilar(fuente);
    }

    @Transactional
    public ReglasActivasDTO guardar(String fuente, String emailAdmin) {
        CompiladorReglas.Resultado resultado = compilador.compilar(fuente);
        if (!resultado.exitoso()) {
            throw new ReglasInvalidasException(resultado.errores());
        }
        reglaTriageRepository.desactivarTodas();
        ReglaTriage guardada = reglaTriageRepository.save(new ReglaTriage(fuente, emailAdmin));
        programaActivo = null;
        log.info("Reglas de triage actualizadas por {} (version {})", emailAdmin, guardada.getId());
        return new ReglasActivasDTO(guardada.getCodigoFuente(), false, guardada.getCreadoEn(), guardada.getCreadoPor());
    }

    @Transactional
    public ReglasActivasDTO restaurarPorDefecto(String emailAdmin) {
        return guardar(ReglasPorDefecto.FUENTE, emailAdmin);
    }

    public PruebaDTO probar(ProbarRequest request) {
        Map<String, Double> contexto = new LinkedHashMap<>();
        if (request.edad() != null) contexto.put("edad", request.edad());
        if (request.presionSistolica() != null) contexto.put("presion_sistolica", request.presionSistolica());
        if (request.presionDiastolica() != null) contexto.put("presion_diastolica", request.presionDiastolica());
        if (request.peso() != null) contexto.put("peso", request.peso());

        CompiladorReglas.Resultado compilacion = compilador.compilar(request.fuente());
        MaquinaVirtual.Resultado ejecucion = compilacion.exitoso()
                ? maquinaVirtual.ejecutar(compilacion.codigoOptimizado(), contexto)
                : null;
        return new PruebaDTO(compilacion, ejecucion, contexto);
    }

    // ---------------------------------------------------------------- estimacion

    /**
     * Calcula la gravedad de una cita con las reglas activas. Devuelve vacio si
     * algo falla, para que quien llama use el calculo fijo de respaldo y la
     * estimacion nunca se quede sin respuesta.
     */
    public Optional<Gravedad> calcularGravedad(Cita cita) {
        try {
            Map<String, Double> contexto = contextoDe(cita);
            MaquinaVirtual.Resultado r = maquinaVirtual.ejecutar(obtenerProgramaActivo(), contexto, false);
            log.debug("Motor de reglas: cita {} -> {} (regla {}, {} pasos)", cita.getId(), r.gravedad(), r.regla(), r.pasos());
            return Optional.of(r.gravedad());
        } catch (RuntimeException e) {
            log.error("El motor de reglas fallo para la cita {}, se usa el calculo fijo", cita.getId(), e);
            return Optional.empty();
        }
    }

    private List<Instruccion> obtenerProgramaActivo() {
        List<Instruccion> programa = programaActivo;
        if (programa == null) {
            String fuente = obtenerActivas().fuente();
            CompiladorReglas.Resultado resultado = compilador.compilar(fuente);
            if (!resultado.exitoso()) {
                throw new IllegalStateException("Las reglas activas no compilan: " + resultado.errores());
            }
            programa = List.copyOf(resultado.codigoOptimizado());
            programaActivo = programa;
        }
        return programa;
    }

    /** Valores de las variables de la tabla de simbolos para una cita. Los datos faltantes no se incluyen (NULO). */
    static Map<String, Double> contextoDe(Cita cita) {
        Map<String, Double> contexto = new LinkedHashMap<>();
        if (cita.getPaciente() != null && cita.getPaciente().getFechaNacimiento() != null) {
            LocalDate nacimiento = cita.getPaciente().getFechaNacimiento();
            contexto.put("edad", (double) Period.between(nacimiento, LocalDate.now()).getYears());
        }
        if (cita.getPresionSistolica() != null) contexto.put("presion_sistolica", cita.getPresionSistolica().doubleValue());
        if (cita.getPresionDiastolica() != null) contexto.put("presion_diastolica", cita.getPresionDiastolica().doubleValue());
        if (cita.getPesoKg() != null) contexto.put("peso", cita.getPesoKg().doubleValue());
        return contexto;
    }
}
