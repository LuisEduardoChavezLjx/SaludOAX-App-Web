package com.saludoax.backend.reglas.intermedio;

/**
 * Una instruccion del codigo intermedio.
 *
 * @param op        codigo de operacion
 * @param argumento operando (variable, constante, etiqueta o nivel); {@code null} si no aplica
 * @param regla     numero de regla (desde 1) que genero la instruccion; 0 para el SINO
 */
public record Instruccion(OpCode op, String argumento, int regla) {

    public static final int REGLA_SINO = 0;

    public Instruccion(OpCode op, int regla) {
        this(op, null, regla);
    }

    /** Misma operacion y argumento, sin importar de que regla proviene. */
    public boolean mismaOperacion(Instruccion otra) {
        return op == otra.op && java.util.Objects.equals(argumento, otra.argumento);
    }

    @Override
    public String toString() {
        if (op == OpCode.LABEL) return argumento + ":";
        return argumento == null ? op.name() : op.name() + " " + argumento;
    }
}
