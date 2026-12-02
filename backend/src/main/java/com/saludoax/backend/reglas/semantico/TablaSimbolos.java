package com.saludoax.backend.reglas.semantico;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de simbolos del lenguaje de reglas.
 *
 * <p>Registra las variables clinicas que una regla puede consultar. Cada
 * simbolo guarda su tipo, unidad, rango clinicamente posible y de donde se
 * obtiene su valor en la base de datos. El usuario no puede declarar variables:
 * la tabla se carga al iniciar cada compilacion y el analizador semantico
 * registra en ella cuantas veces se usa cada simbolo.</p>
 */
public class TablaSimbolos {

    public enum Tipo { NUMERO, BOOLEANO }

    /**
     * @param nombre      identificador que se escribe en las reglas
     * @param tipo        tipo de dato
     * @param unidad      unidad de medida
     * @param minimo      valor minimo clinicamente posible
     * @param maximo      valor maximo clinicamente posible
     * @param origen      de donde se obtiene el valor al evaluar una cita
     * @param descripcion texto de ayuda
     */
    public record Simbolo(String nombre, Tipo tipo, String unidad, double minimo, double maximo,
                          String origen, String descripcion) {}

    /** Entrada de la tabla tal como se muestra en la interfaz (incluye conteo de usos). */
    public record EntradaTabla(String nombre, Tipo tipo, String unidad, double minimo, double maximo,
                               String origen, String descripcion, int usos) {}

    private static final List<Simbolo> VARIABLES_CLINICAS = List.of(
            new Simbolo("edad", Tipo.NUMERO, "años", 0, 120,
                    "pacientes.fecha_nacimiento", "Edad del paciente calculada a partir de su fecha de nacimiento"),
            new Simbolo("presion_sistolica", Tipo.NUMERO, "mmHg", 50, 300,
                    "citas.presion_sistolica", "Presion arterial sistolica registrada al agendar la cita"),
            new Simbolo("presion_diastolica", Tipo.NUMERO, "mmHg", 30, 200,
                    "citas.presion_diastolica", "Presion arterial diastolica registrada al agendar la cita"),
            new Simbolo("peso", Tipo.NUMERO, "kg", 1, 400,
                    "citas.peso_kg", "Peso del paciente registrado al agendar la cita")
    );

    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();
    private final Map<String, Integer> usos = new LinkedHashMap<>();

    public TablaSimbolos() {
        for (Simbolo s : VARIABLES_CLINICAS) {
            simbolos.put(s.nombre(), s);
            usos.put(s.nombre(), 0);
        }
    }

    public Simbolo buscar(String nombre) {
        return simbolos.get(nombre);
    }

    public boolean existe(String nombre) {
        return simbolos.containsKey(nombre);
    }

    public void registrarUso(String nombre) {
        usos.computeIfPresent(nombre, (k, v) -> v + 1);
    }

    public Collection<Simbolo> simbolos() {
        return simbolos.values();
    }

    public List<EntradaTabla> entradas() {
        List<EntradaTabla> lista = new ArrayList<>();
        for (Simbolo s : simbolos.values()) {
            lista.add(new EntradaTabla(s.nombre(), s.tipo(), s.unidad(), s.minimo(), s.maximo(),
                    s.origen(), s.descripcion(), usos.get(s.nombre())));
        }
        return lista;
    }

    /**
     * Busca el simbolo con nombre mas parecido (distancia de Levenshtein o
     * prefijo comun) para sugerirlo en el mensaje de error.
     */
    public String sugerir(String nombre) {
        String mejor = null;
        int mejorDistancia = Integer.MAX_VALUE;
        for (String candidato : simbolos.keySet()) {
            if (candidato.startsWith(nombre.toLowerCase()) || nombre.toLowerCase().startsWith(candidato)) {
                return candidato;
            }
            int d = distancia(nombre.toLowerCase(), candidato);
            if (d < mejorDistancia) {
                mejorDistancia = d;
                mejor = candidato;
            }
        }
        return mejorDistancia <= 3 ? mejor : null;
    }

    private static int distancia(String a, String b) {
        int[] previo = new int[b.length() + 1];
        int[] actual = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) previo[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            actual[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                actual[j] = Math.min(Math.min(actual[j - 1] + 1, previo[j] + 1), previo[j - 1] + costo);
            }
            int[] tmp = previo;
            previo = actual;
            actual = tmp;
        }
        return previo[b.length()];
    }
}
