package com.saludoax.backend.reglas.intermedio;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.reglas.sintactico.Expr;
import com.saludoax.backend.reglas.sintactico.Programa;

import java.util.ArrayList;
import java.util.List;

/**
 * Traduce el AST a codigo intermedio de pila. Esquema de traduccion:
 *
 * <pre>
 *   SI cond ENTONCES GRAVEDAD g      ==&gt;   [codigo de cond]
 *                                            JMPF Ln
 *                                            SET_GRAVEDAD g
 *                                            HALT
 *                                          Ln:
 *   SINO GRAVEDAD d                  ==&gt;   SET_GRAVEDAD d
 *                                            HALT
 *
 *   a op b   ==&gt;   [codigo de a] [codigo de b] OP      (recorrido postorden)
 * </pre>
 *
 * Las expresiones se recorren en postorden, de modo que el codigo resultante
 * equivale a la notacion polaca inversa de cada condicion.
 */
public class GeneradorCodigo {

    private final List<Instruccion> codigo = new ArrayList<>();
    private int numeroRegla;

    public List<Instruccion> generar(Programa programa) {
        codigo.clear();
        numeroRegla = 0;
        for (Programa.Regla regla : programa.reglas()) {
            numeroRegla++;
            String etiqueta = "L" + numeroRegla;
            expresion(regla.condicion());
            emitir(OpCode.JMPF, etiqueta);
            emitir(OpCode.SET_GRAVEDAD, regla.nivel().name());
            emitir(OpCode.HALT, null);
            emitir(OpCode.LABEL, etiqueta);
        }
        numeroRegla = Instruccion.REGLA_SINO;
        Gravedad porDefecto = programa.porDefecto() != null ? programa.porDefecto() : Gravedad.LEVE;
        emitir(OpCode.SET_GRAVEDAD, porDefecto.name());
        emitir(OpCode.HALT, null);
        return new ArrayList<>(codigo);
    }

    private void expresion(Expr e) {
        switch (e) {
            case Expr.Numero n -> emitir(OpCode.PUSH, Expr.formatearNumero(n.valor()));
            case Expr.Booleano b -> emitir(OpCode.PUSH, b.valor() ? "VERDADERO" : "FALSO");
            case Expr.Variable v -> emitir(OpCode.LOAD, v.nombre());
            case Expr.Unaria u -> {
                expresion(u.operando());
                emitir(switch (u.operador()) {
                    case NO -> OpCode.NOT;
                    default -> OpCode.NEG;
                }, null);
            }
            case Expr.Binaria b -> {
                expresion(b.izquierda());
                expresion(b.derecha());
                emitir(switch (b.operador()) {
                    case Y -> OpCode.AND;
                    case O -> OpCode.OR;
                    case MAYOR -> OpCode.GT;
                    case MAYOR_IGUAL -> OpCode.GE;
                    case MENOR -> OpCode.LT;
                    case MENOR_IGUAL -> OpCode.LE;
                    case IGUAL -> OpCode.EQ;
                    case DIFERENTE -> OpCode.NE;
                    case MAS -> OpCode.ADD;
                    case MENOS -> OpCode.SUB;
                    case POR -> OpCode.MUL;
                    case ENTRE -> OpCode.DIV;
                    default -> throw new IllegalStateException("Operador binario inesperado: " + b.operador());
                }, null);
            }
        }
    }

    private void emitir(OpCode op, String argumento) {
        codigo.add(new Instruccion(op, argumento, numeroRegla));
    }
}
