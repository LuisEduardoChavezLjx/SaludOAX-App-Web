package com.saludoax.backend.reglas;

/**
 * Error o advertencia detectado en alguna fase de la compilacion.
 *
 * @param fase    LEXICO, SINTACTICO o SEMANTICO
 * @param linea   linea de la fuente (desde 1)
 * @param columna columna de la fuente (desde 1)
 * @param mensaje descripcion legible para el usuario
 */
public record ErrorCompilacion(Fase fase, int linea, int columna, String mensaje) {

    public enum Fase { LEXICO, SINTACTICO, SEMANTICO }

    @Override
    public String toString() {
        String nombre = switch (fase) {
            case LEXICO -> "Error lexico";
            case SINTACTICO -> "Error sintactico";
            case SEMANTICO -> "Error semantico";
        };
        return nombre + " (linea " + linea + ", columna " + columna + "): " + mensaje;
    }
}
