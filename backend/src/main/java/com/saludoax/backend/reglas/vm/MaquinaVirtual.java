package com.saludoax.backend.reglas.vm;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.reglas.intermedio.Instruccion;
import com.saludoax.backend.reglas.intermedio.OpCode;
import com.saludoax.backend.reglas.semantico.TablaSimbolos;
import com.saludoax.backend.reglas.sintactico.Expr;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Maquina virtual de pila que ejecuta el codigo intermedio.
 *
 * <p>Ciclo de cada instruccion: identificar la operacion, obtener sus operandos
 * (de la pila, de la variable clinica o del argumento), validarlos, ejecutar y
 * avanzar el contador de programa. Cada paso queda en una traza para mostrar en
 * la interfaz como se llego al resultado.</p>
 *
 * <p>Valores en la pila: {@code Double}, {@code Boolean} o {@code null} (dato no
 * registrado). Reglas para NULO: una operacion aritmetica con NULO da NULO y
 * una comparacion con NULO da FALSO, igual que el calculo determinista original
 * ({@code sistolica != null && sistolica >= 180}).</p>
 */
public class MaquinaVirtual {

    private static final int MAX_PASOS = 10_000;

    /**
     * @param gravedad  nivel calculado
     * @param regla     regla que lo asigno (0 = SINO)
     * @param pasos     instrucciones ejecutadas
     * @param traza     una linea por instruccion ejecutada
     */
    public record Resultado(Gravedad gravedad, int regla, int pasos, List<String> traza) {}

    /** Error en tiempo de ejecucion (codigo mal formado o variable inexistente). */
    public static class ErrorEjecucion extends RuntimeException {
        public ErrorEjecucion(String mensaje) { super(mensaje); }
    }

    private final TablaSimbolos tabla;

    public MaquinaVirtual(TablaSimbolos tabla) {
        this.tabla = tabla;
    }

    public Resultado ejecutar(List<Instruccion> codigo, Map<String, Double> contexto) {
        return ejecutar(codigo, contexto, true);
    }

    public Resultado ejecutar(List<Instruccion> codigo, Map<String, Double> contexto, boolean conTraza) {
        Map<String, Integer> etiquetas = resolverEtiquetas(codigo);
        Deque<Object> pila = new ArrayDeque<>();
        List<String> traza = new ArrayList<>();

        int pc = 0;
        int pasos = 0;
        while (pc < codigo.size()) {
            if (++pasos > MAX_PASOS) throw new ErrorEjecucion("Se excedio el limite de " + MAX_PASOS + " pasos");

            Instruccion ins = codigo.get(pc);
            int siguiente = pc + 1;
            String detalle = "";

            switch (ins.op()) {
                case LOAD -> {
                    if (!tabla.existe(ins.argumento())) {
                        throw new ErrorEjecucion("Variable desconocida en tiempo de ejecucion: " + ins.argumento());
                    }
                    Double valor = contexto.get(ins.argumento());
                    pila.push(valor == null ? Nulo.VALOR : valor);
                    detalle = ins.argumento() + " = " + mostrar(valor);
                }
                case PUSH -> {
                    Object valor = constante(ins.argumento());
                    pila.push(valor);
                }
                case NEG -> {
                    Double a = numero(sacar(pila));
                    pila.push(a == null ? Nulo.VALOR : -a);
                }
                case ADD, SUB, MUL, DIV -> {
                    Double b = numero(sacar(pila));
                    Double a = numero(sacar(pila));
                    Object r;
                    if (a == null || b == null) {
                        r = Nulo.VALOR;
                    } else {
                        r = switch (ins.op()) {
                            case ADD -> a + b;
                            case SUB -> a - b;
                            case MUL -> a * b;
                            default -> b == 0 ? Nulo.VALOR : a / b;
                        };
                    }
                    pila.push(r);
                    detalle = mostrar(a) + " " + simbolo(ins.op()) + " " + mostrar(b) + " = " + mostrar(r);
                }
                case GT, GE, LT, LE, EQ, NE -> {
                    Double b = numero(sacar(pila));
                    Double a = numero(sacar(pila));
                    boolean r = a != null && b != null && switch (ins.op()) {
                        case GT -> a > b;
                        case GE -> a >= b;
                        case LT -> a < b;
                        case LE -> a <= b;
                        case EQ -> a.equals(b);
                        default -> !a.equals(b);
                    };
                    pila.push(r);
                    detalle = mostrar(a) + " " + simbolo(ins.op()) + " " + mostrar(b) + " = " + mostrar(r);
                }
                case AND, OR -> {
                    boolean b = booleano(sacar(pila));
                    boolean a = booleano(sacar(pila));
                    boolean r = ins.op() == OpCode.AND ? a && b : a || b;
                    pila.push(r);
                    detalle = mostrar(a) + " " + (ins.op() == OpCode.AND ? "Y" : "O") + " " + mostrar(b) + " = " + mostrar(r);
                }
                case NOT -> {
                    boolean a = booleano(sacar(pila));
                    pila.push(!a);
                    detalle = "NO " + mostrar(a) + " = " + mostrar(!a);
                }
                case JMPF -> {
                    boolean condicion = booleano(sacar(pila));
                    if (!condicion) {
                        siguiente = destino(etiquetas, ins.argumento());
                        detalle = "condicion FALSO, salta a " + ins.argumento();
                    } else {
                        detalle = "condicion VERDADERO, continua";
                    }
                }
                case JMP -> {
                    siguiente = destino(etiquetas, ins.argumento());
                    detalle = "salta a " + ins.argumento();
                }
                case LABEL -> { /* sin efecto */ }
                case SET_GRAVEDAD -> {
                    Gravedad g;
                    try {
                        g = Gravedad.valueOf(ins.argumento());
                    } catch (IllegalArgumentException | NullPointerException e) {
                        throw new ErrorEjecucion("Nivel de gravedad invalido: " + ins.argumento());
                    }
                    if (conTraza) traza.add(linea(pc, ins, "resultado = " + g));
                    int siguienteIns = pc + 1;
                    if (siguienteIns < codigo.size() && codigo.get(siguienteIns).op() == OpCode.HALT) {
                        if (conTraza) traza.add(linea(siguienteIns, codigo.get(siguienteIns), "fin"));
                        pasos++;
                    }
                    return new Resultado(g, ins.regla(), pasos, traza);
                }
                case HALT -> throw new ErrorEjecucion("HALT sin haber fijado una gravedad");
            }

            if (conTraza && ins.op() != OpCode.LABEL) {
                traza.add(linea(pc, ins, detalle.isEmpty() ? "pila: " + mostrarPila(pila) : detalle));
            }
            pc = siguiente;
        }
        throw new ErrorEjecucion("El programa termino sin fijar una gravedad");
    }

    // ---------------------------------------------------------------- utilidades

    /** Marcador de dato no registrado (ArrayDeque no admite null). */
    private enum Nulo { VALOR }

    private static Map<String, Integer> resolverEtiquetas(List<Instruccion> codigo) {
        Map<String, Integer> etiquetas = new HashMap<>();
        for (int i = 0; i < codigo.size(); i++) {
            if (codigo.get(i).op() == OpCode.LABEL) etiquetas.put(codigo.get(i).argumento(), i);
        }
        return etiquetas;
    }

    private static int destino(Map<String, Integer> etiquetas, String etiqueta) {
        Integer d = etiquetas.get(etiqueta);
        if (d == null) throw new ErrorEjecucion("Etiqueta inexistente: " + etiqueta);
        return d;
    }

    private static Object sacar(Deque<Object> pila) {
        if (pila.isEmpty()) throw new ErrorEjecucion("Pila vacia");
        return pila.pop();
    }

    private static Double numero(Object v) {
        if (v == Nulo.VALOR) return null;
        if (v instanceof Double d) return d;
        throw new ErrorEjecucion("Se esperaba un numero en la pila, se encontro " + v);
    }

    private static boolean booleano(Object v) {
        if (v instanceof Boolean b) return b;
        throw new ErrorEjecucion("Se esperaba VERDADERO o FALSO en la pila, se encontro " + v);
    }

    private static Object constante(String arg) {
        if ("VERDADERO".equals(arg)) return Boolean.TRUE;
        if ("FALSO".equals(arg)) return Boolean.FALSE;
        try {
            return Double.parseDouble(arg);
        } catch (NumberFormatException | NullPointerException e) {
            throw new ErrorEjecucion("Constante invalida: " + arg);
        }
    }

    private static String simbolo(OpCode op) {
        return switch (op) {
            case ADD -> "+";
            case SUB -> "-";
            case MUL -> "*";
            case DIV -> "/";
            case GT -> ">";
            case GE -> ">=";
            case LT -> "<";
            case LE -> "<=";
            case EQ -> "==";
            case NE -> "!=";
            default -> op.name();
        };
    }

    private static String mostrar(Object v) {
        if (v == null || v == Nulo.VALOR) return "NULO";
        if (v instanceof Boolean b) return b ? "VERDADERO" : "FALSO";
        if (v instanceof Double d) return Expr.formatearNumero(d);
        return String.valueOf(v);
    }

    private static String mostrarPila(Deque<Object> pila) {
        List<String> elementos = new ArrayList<>();
        pila.descendingIterator().forEachRemaining(v -> elementos.add(mostrar(v)));
        return "[" + String.join(", ", elementos) + "]";
    }

    private static String linea(int pc, Instruccion ins, String detalle) {
        return String.format(Locale.ROOT, "%03d  %-28s %s", pc, ins.toString(), detalle);
    }
}
