package com.saludoax.backend.reglas.sintactico;

import java.util.Locale;

/**
 * Nodos de expresion del arbol sintactico abstracto (AST).
 *
 * <p>Cada nodo guarda la linea y columna de la fuente para que el analisis
 * semantico pueda reportar errores en el lugar exacto.</p>
 */
public sealed interface Expr permits Expr.Numero, Expr.Booleano, Expr.Variable, Expr.Unaria, Expr.Binaria {

    int linea();
    int columna();

    record Numero(double valor, int linea, int columna) implements Expr {}

    record Booleano(boolean valor, int linea, int columna) implements Expr {}

    record Variable(String nombre, int linea, int columna) implements Expr {}

    record Unaria(Operador operador, Expr operando, int linea, int columna) implements Expr {}

    record Binaria(Operador operador, Expr izquierda, Expr derecha, int linea, int columna) implements Expr {}

    /**
     * Representacion textual canonica, totalmente parentizada e independiente
     * de la posicion. Dos expresiones con el mismo texto son estructuralmente
     * iguales; el optimizador lo usa para detectar condiciones repetidas.
     */
    static String aTexto(Expr e) {
        return switch (e) {
            case Numero n -> formatearNumero(n.valor());
            case Booleano b -> b.valor() ? "VERDADERO" : "FALSO";
            case Variable v -> v.nombre();
            case Unaria u -> u.operador() == Operador.NO
                    ? "NO " + aTexto(u.operando())
                    : "-" + aTexto(u.operando());
            case Binaria b -> "(" + aTexto(b.izquierda()) + " " + b.operador().simbolo() + " " + aTexto(b.derecha()) + ")";
        };
    }

    static String formatearNumero(double valor) {
        if (valor == Math.rint(valor) && !Double.isInfinite(valor) && Math.abs(valor) < 1e15) {
            return String.valueOf((long) valor);
        }
        return String.format(Locale.ROOT, "%s", valor);
    }
}
