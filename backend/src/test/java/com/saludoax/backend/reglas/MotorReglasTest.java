package com.saludoax.backend.reglas;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.reglas.ErrorCompilacion.Fase;
import com.saludoax.backend.reglas.intermedio.Instruccion;
import com.saludoax.backend.reglas.intermedio.OpCode;
import com.saludoax.backend.reglas.semantico.TablaSimbolos;
import com.saludoax.backend.reglas.vm.MaquinaVirtual;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del motor de reglas. No levantan Spring: el motor es Java puro.
 */
class MotorReglasTest {

    private final CompiladorReglas compilador = new CompiladorReglas();
    private final MaquinaVirtual vm = new MaquinaVirtual(new TablaSimbolos());

    // ------------------------------------------------------------------ reglas por defecto

    @Test
    void reglasPorDefectoCompilanSinErroresNiAdvertencias() {
        CompiladorReglas.Resultado r = compilador.compilar(ReglasPorDefecto.FUENTE);
        assertTrue(r.exitoso(), () -> "Errores: " + r.errores());
        assertTrue(r.advertencias().isEmpty(), () -> "Advertencias: " + r.advertencias());
        assertEquals(4, r.tablaSimbolos().size());
    }

    /**
     * Compara las reglas por defecto contra el calculo determinista original
     * en todos los valores frontera y en 200 000 combinaciones aleatorias.
     */
    @Test
    void reglasPorDefectoEquivalenAlCalculoOriginal() {
        List<Instruccion> codigo = compilador.compilar(ReglasPorDefecto.FUENTE).codigoOptimizado();

        Integer[] sistolicas = {null, 50, 89, 90, 91, 139, 140, 141, 179, 180, 181, 300};
        Integer[] diastolicas = {null, 30, 89, 90, 91, 119, 120, 121, 200};
        Integer[] edades = {null, 0, 30, 64, 65, 66, 110};
        for (Integer s : sistolicas) {
            for (Integer d : diastolicas) {
                for (Integer e : edades) {
                    comparar(codigo, s, d, e);
                }
            }
        }

        Random azar = new Random(42);
        for (int i = 0; i < 200_000; i++) {
            Integer s = azar.nextInt(10) == 0 ? null : 50 + azar.nextInt(251);
            Integer d = azar.nextInt(10) == 0 ? null : 30 + azar.nextInt(171);
            Integer e = azar.nextInt(10) == 0 ? null : azar.nextInt(121);
            comparar(codigo, s, d, e);
        }
    }

    private void comparar(List<Instruccion> codigo, Integer s, Integer d, Integer e) {
        Map<String, Double> ctx = new HashMap<>();
        if (s != null) ctx.put("presion_sistolica", s.doubleValue());
        if (d != null) ctx.put("presion_diastolica", d.doubleValue());
        if (e != null) ctx.put("edad", e.doubleValue());
        Gravedad esperada = calculoOriginal(s, d, e);
        Gravedad obtenida = vm.ejecutar(codigo, ctx, false).gravedad();
        assertEquals(esperada, obtenida, "sistolica=" + s + " diastolica=" + d + " edad=" + e);
    }

    /** Copia literal de la logica de FallbackEstimacionService antes del motor. */
    private static Gravedad calculoOriginal(Integer sistolica, Integer diastolica, Integer edad) {
        Gravedad g = Gravedad.LEVE;
        boolean crisis = (sistolica != null && sistolica >= 180) || (diastolica != null && diastolica >= 120);
        boolean hipertension = (sistolica != null && sistolica >= 140) || (diastolica != null && diastolica >= 90);
        boolean hipotension = sistolica != null && sistolica < 90;
        if (crisis) g = Gravedad.URGENTE;
        else if (hipertension || hipotension) g = Gravedad.MODERADA;
        if (edad != null && edad >= 65 && g != Gravedad.URGENTE) {
            g = g == Gravedad.LEVE ? Gravedad.MODERADA : Gravedad.URGENTE;
        }
        return g;
    }

    // ------------------------------------------------------------------ errores por fase

    @Test
    void errorLexicoCaracterNoReconocido() {
        CompiladorReglas.Resultado r = compilador.compilar("SI edad >= 6@5 ENTONCES GRAVEDAD LEVE");
        assertFalse(r.exitoso());
        assertEquals(Fase.LEXICO, r.errores().get(0).fase());
        assertTrue(r.errores().get(0).mensaje().contains("'@'"));
        assertEquals(13, r.errores().get(0).columna());
    }

    @Test
    void errorLexicoNumeroMalFormado() {
        CompiladorReglas.Resultado r = compilador.compilar("SI peso > 80. ENTONCES GRAVEDAD LEVE");
        assertEquals(Fase.LEXICO, r.errores().get(0).fase());
    }

    @Test
    void errorSintacticoFaltaEntonces() {
        CompiladorReglas.Resultado r = compilador.compilar("SI edad >= 65 GRAVEDAD MODERADA");
        assertFalse(r.exitoso());
        assertEquals(Fase.SINTACTICO, r.errores().get(0).fase());
        assertTrue(r.errores().get(0).mensaje().contains("ENTONCES"));
    }

    @Test
    void errorSintacticoFaltaCondicionYOperando() {
        assertTrue(compilador.compilar("SI ENTONCES GRAVEDAD LEVE").errores().get(0).mensaje().contains("condicion"));
        assertTrue(compilador.compilar("SI edad >= ENTONCES GRAVEDAD LEVE").errores().get(0).mensaje().contains("operando"));
    }

    @Test
    void errorSintacticoReportaTodasLasLineas() {
        CompiladorReglas.Resultado r = compilador.compilar("""
                SI edad >= 65 GRAVEDAD MODERADA
                SI peso > 100 ENTONCES GRAVEDAD
                ENCENDER led1
                """);
        assertEquals(3, r.errores().size());
        assertEquals(1, r.errores().get(0).linea());
        assertEquals(2, r.errores().get(1).linea());
        assertEquals(3, r.errores().get(2).linea());
    }

    @Test
    void errorSintacticoSinoDebeSerElUltimo() {
        CompiladorReglas.Resultado r = compilador.compilar("SINO GRAVEDAD LEVE\nSI edad > 65 ENTONCES GRAVEDAD URGENTE");
        assertEquals(Fase.SINTACTICO, r.errores().get(0).fase());
    }

    @Test
    void errorSemanticoVariableNoDeclaradaConSugerencia() {
        CompiladorReglas.Resultado r = compilador.compilar("SI presion >= 180 ENTONCES GRAVEDAD URGENTE");
        assertEquals(Fase.SEMANTICO, r.errores().get(0).fase());
        assertTrue(r.errores().get(0).mensaje().contains("presion_sistolica"));
    }

    @Test
    void errorSemanticoTiposIncompatibles() {
        assertEquals(Fase.SEMANTICO, compilador.compilar("SI edad + 5 ENTONCES GRAVEDAD LEVE").errores().get(0).fase());
        assertEquals(Fase.SEMANTICO, compilador.compilar("SI edad >= 65 Y 3 ENTONCES GRAVEDAD LEVE").errores().get(0).fase());
        assertEquals(Fase.SEMANTICO, compilador.compilar("SI VERDADERO > 2 ENTONCES GRAVEDAD LEVE").errores().get(0).fase());
        assertEquals(Fase.SEMANTICO, compilador.compilar("SI peso / 0 > 1 ENTONCES GRAVEDAD LEVE").errores().get(0).fase());
    }

    @Test
    void advertenciaComparacionFueraDeRango() {
        CompiladorReglas.Resultado r = compilador.compilar("SI presion_sistolica > 1800 ENTONCES GRAVEDAD URGENTE\nSINO GRAVEDAD LEVE");
        assertTrue(r.exitoso());
        assertTrue(r.advertencias().get(0).mensaje().contains("nunca"));
    }

    // ------------------------------------------------------------------ optimizacion

    @Test
    void optimizacionPliegaConstantesYEliminaReglasRedundantes() {
        CompiladorReglas.Resultado r = compilador.compilar("""
                SI edad >= 60 + 5 Y VERDADERO ENTONCES GRAVEDAD MODERADA
                SI edad >= 65 ENTONCES GRAVEDAD URGENTE
                SI 3 > 5 ENTONCES GRAVEDAD URGENTE
                SI peso > 100 ENTONCES GRAVEDAD LEVE
                SINO GRAVEDAD LEVE
                """);
        assertTrue(r.exitoso());
        List<String> tecnicas = r.optimizaciones().stream().map(o -> o.tecnica()).toList();
        assertTrue(tecnicas.contains("Plegado de constantes"));
        assertTrue(tecnicas.contains("Simplificacion algebraica"));
        assertTrue(tecnicas.contains("Regla duplicada"));
        assertTrue(tecnicas.contains("Regla redundante con SINO"));

        // Solo sobrevive la regla 1 (ya plegada) y el SINO
        List<String> esperado = List.of("LOAD edad", "PUSH 65", "GE", "JMPF L1", "SET_GRAVEDAD MODERADA",
                "HALT", "L1:", "SET_GRAVEDAD LEVE", "HALT");
        assertEquals(esperado, r.codigoOptimizado().stream().map(Instruccion::toString).toList());
    }

    @Test
    void reglaSiempreVerdaderaVuelveInalcanzableLoDemas() {
        CompiladorReglas.Resultado r = compilador.compilar("""
                SI 1 < 2 ENTONCES GRAVEDAD MODERADA
                SI edad >= 65 ENTONCES GRAVEDAD URGENTE
                SINO GRAVEDAD LEVE
                """);
        assertEquals(List.of("SET_GRAVEDAD MODERADA", "HALT"),
                r.codigoOptimizado().stream().map(Instruccion::toString).toList());
    }

    /**
     * Prueba de propiedad: para programas generados al azar, el codigo
     * optimizado y el original deben dar la misma gravedad para cualquier
     * paciente. Es la demostracion empirica de que las optimizaciones
     * conservan el comportamiento.
     */
    @Test
    void optimizadorConservaElResultado() {
        Random azar = new Random(7);
        for (int p = 0; p < 400; p++) {
            String fuente = programaAleatorio(azar);
            CompiladorReglas.Resultado r = compilador.compilar(fuente);
            assertTrue(r.exitoso(), () -> fuente + "\n" + r.errores());
            for (int k = 0; k < 200; k++) {
                Map<String, Double> ctx = contextoAleatorio(azar);
                Gravedad original = vm.ejecutar(r.codigoIntermedio(), ctx, false).gravedad();
                Gravedad optimizada = vm.ejecutar(r.codigoOptimizado(), ctx, false).gravedad();
                assertEquals(original, optimizada, () -> fuente + "\ncontexto=" + ctx);
            }
            assertTrue(r.codigoOptimizado().size() <= r.codigoIntermedio().size());
        }
    }

    // ------------------------------------------------------------------ maquina virtual

    @Test
    void maquinaVirtualTrataDatoFaltanteComoComparacionFalsa() {
        List<Instruccion> codigo = compilador.compilar("SI presion_sistolica < 90 ENTONCES GRAVEDAD MODERADA\nSINO GRAVEDAD LEVE")
                .codigoOptimizado();
        MaquinaVirtual.Resultado r = vm.ejecutar(codigo, Map.of());
        assertEquals(Gravedad.LEVE, r.gravedad());
        assertEquals(Instruccion.REGLA_SINO, r.regla());
        assertFalse(r.traza().isEmpty());
    }

    @Test
    void maquinaVirtualRechazaCodigoMalFormado() {
        List<Instruccion> codigo = List.of(new Instruccion(OpCode.LOAD, "temperatura", 1));
        try {
            vm.ejecutar(codigo, Map.of());
            throw new AssertionError("Debio fallar");
        } catch (MaquinaVirtual.ErrorEjecucion esperado) {
            assertTrue(esperado.getMessage().contains("temperatura"));
        }
    }

    // ------------------------------------------------------------------ generadores aleatorios

    private static final String[] VARIABLES = {"edad", "presion_sistolica", "presion_diastolica", "peso"};
    private static final String[] RELACIONALES = {">", ">=", "<", "<=", "==", "!="};
    private static final String[] NIVELES = {"LEVE", "MODERADA", "URGENTE"};

    private static String programaAleatorio(Random azar) {
        StringBuilder sb = new StringBuilder();
        int reglas = 1 + azar.nextInt(5);
        for (int i = 0; i < reglas; i++) {
            sb.append("SI ").append(condicion(azar, 3))
              .append(" ENTONCES GRAVEDAD ").append(NIVELES[azar.nextInt(3)]).append('\n');
            if (azar.nextInt(4) == 0 && i > 0) {   // a veces repite una regla para provocar duplicados
                sb.append(sb.substring(0, sb.indexOf("\n") + 1));
            }
        }
        if (azar.nextBoolean()) sb.append("SINO GRAVEDAD ").append(NIVELES[azar.nextInt(3)]).append('\n');
        return sb.toString();
    }

    private static String condicion(Random azar, int profundidad) {
        int opcion = profundidad == 0 ? azar.nextInt(3) : azar.nextInt(7);
        return switch (opcion) {
            case 0, 1 -> numero(azar, 2) + " " + RELACIONALES[azar.nextInt(RELACIONALES.length)] + " " + numero(azar, 2);
            case 2 -> azar.nextBoolean() ? "VERDADERO" : "FALSO";
            case 3 -> "(" + condicion(azar, profundidad - 1) + " Y " + condicion(azar, profundidad - 1) + ")";
            case 4 -> "(" + condicion(azar, profundidad - 1) + " O " + condicion(azar, profundidad - 1) + ")";
            case 5 -> "NO " + condicion(azar, profundidad - 1);
            default -> "NO NO " + condicion(azar, profundidad - 1);
        };
    }

    private static String numero(Random azar, int profundidad) {
        int opcion = profundidad == 0 ? azar.nextInt(2) : azar.nextInt(5);
        return switch (opcion) {
            case 0 -> VARIABLES[azar.nextInt(VARIABLES.length)];
            case 1 -> String.valueOf(azar.nextInt(200));
            case 2 -> "(" + numero(azar, profundidad - 1) + " + " + numero(azar, profundidad - 1) + ")";
            case 3 -> "(" + numero(azar, profundidad - 1) + " * " + numero(azar, profundidad - 1) + ")";
            default -> "(" + numero(azar, profundidad - 1) + " - " + numero(azar, profundidad - 1) + ")";
        };
    }

    private static Map<String, Double> contextoAleatorio(Random azar) {
        Map<String, Double> ctx = new HashMap<>();
        for (String v : VARIABLES) {
            if (azar.nextInt(6) != 0) ctx.put(v, (double) azar.nextInt(200));
        }
        return ctx;
    }
}
