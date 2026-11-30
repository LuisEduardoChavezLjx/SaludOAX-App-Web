package com.saludoax.backend.reglas.optimizacion;

import com.saludoax.backend.reglas.intermedio.Instruccion;
import com.saludoax.backend.reglas.intermedio.OpCode;
import com.saludoax.backend.reglas.sintactico.Expr;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Optimizador de codigo intermedio. Aplica varias pasadas hasta llegar a un
 * punto fijo (ninguna pasada cambia nada).
 *
 * <p><b>Por que las transformaciones conservan el comportamiento:</b> en este
 * lenguaje ninguna instruccion tiene efectos externos. LOAD solo lee datos de la
 * cita, las operaciones aritmeticas, relacionales y logicas son funciones puras
 * y la unica instruccion que produce un resultado es SET_GRAVEDAD, siempre
 * seguida de HALT. Por lo tanto el resultado de un programa depende solo de
 * que SET_GRAVEDAD se alcanza primero, y cualquier transformacion que no cambie
 * cual se alcanza para ninguna entrada es valida. A diferencia de un comando
 * como SEND_EMAIL, aqui eliminar o adelantar un calculo no es observable.</p>
 *
 * <p>Detalle importante: un dato no registrado se representa como NULO, y toda
 * comparacion con NULO da FALSO. Por eso NO se transforma {@code NOT (a >= b)}
 * en {@code a < b}: con a = NULO la primera da VERDADERO y la segunda FALSO.</p>
 */
public class Optimizador {

    /**
     * Registro de una optimizacion aplicada.
     *
     * @param tecnica       nombre de la tecnica
     * @param regla         regla afectada (0 = SINO)
     * @param antes         fragmento de codigo original
     * @param despues       fragmento resultante (vacio si se elimino)
     * @param justificacion por que la transformacion no cambia el resultado
     */
    public record Optimizacion(String tecnica, int regla, String antes, String despues, String justificacion) {}

    private static final int MAX_PASADAS = 100;

    private final List<Optimizacion> aplicadas = new ArrayList<>();

    public List<Instruccion> optimizar(List<Instruccion> original) {
        List<Instruccion> codigo = new ArrayList<>(original);
        aplicadas.clear();
        for (int i = 0; i < MAX_PASADAS; i++) {
            boolean cambio = plegarConstantes(codigo)
                    | simplificarBooleanos(codigo)
                    | resolverSaltosConstantes(codigo)
                    | eliminarCodigoInalcanzable(codigo)
                    | eliminarEtiquetasSinUso(codigo)
                    | eliminarReglasDuplicadas(codigo)
                    | eliminarReglasIgualesAlSino(codigo);
            if (!cambio) break;
        }
        return codigo;
    }

    public List<Optimizacion> getAplicadas() {
        return aplicadas;
    }

    // ------------------------------------------------------------------
    // 1. Plegado de constantes
    //    PUSH a ; PUSH b ; OP   ==>  PUSH (a OP b)
    //    PUSH a ; NEG           ==>  PUSH -a
    //    PUSH a ; NOT           ==>  PUSH (NO a)
    // ------------------------------------------------------------------
    private boolean plegarConstantes(List<Instruccion> c) {
        boolean cambio = false;
        for (int i = 0; i < c.size(); i++) {
            Instruccion op = c.get(i);

            if (i >= 2 && esPush(c.get(i - 2)) && esPush(c.get(i - 1))
                    && (op.op().esAritmetica() || op.op().esRelacional() || op.op().esLogicaBinaria())) {
                String resultado = evaluar(op.op(), c.get(i - 2).argumento(), c.get(i - 1).argumento());
                if (resultado != null) {
                    String antes = texto(c.subList(i - 2, i + 1));
                    Instruccion nueva = new Instruccion(OpCode.PUSH, resultado, op.regla());
                    reemplazar(c, i - 2, 3, nueva);
                    registrar("Plegado de constantes", op.regla(), antes, nueva.toString(),
                            "La operacion solo usa constantes, asi que su resultado es el mismo para cualquier "
                                    + "paciente y puede calcularse una sola vez al compilar.");
                    i -= 2;
                    cambio = true;
                }
            } else if (i >= 1 && esPush(c.get(i - 1)) && (op.op() == OpCode.NEG || op.op() == OpCode.NOT)) {
                String a = c.get(i - 1).argumento();
                String resultado = op.op() == OpCode.NEG
                        ? (esNumero(a) ? Expr.formatearNumero(-Double.parseDouble(a)) : null)
                        : (esBooleano(a) ? (a.equals("VERDADERO") ? "FALSO" : "VERDADERO") : null);
                if (resultado != null) {
                    String antes = texto(c.subList(i - 1, i + 1));
                    Instruccion nueva = new Instruccion(OpCode.PUSH, resultado, op.regla());
                    reemplazar(c, i - 1, 2, nueva);
                    registrar("Plegado de constantes", op.regla(), antes, nueva.toString(),
                            "El operando es una constante, el resultado se conoce al compilar.");
                    i -= 1;
                    cambio = true;
                }
            }
        }
        return cambio;
    }

    // ------------------------------------------------------------------
    // 2. Simplificacion algebraica de booleanos
    //    x ; PUSH VERDADERO ; AND   ==>  x        (x Y VERDADERO = x)
    //    x ; PUSH FALSO ; OR        ==>  x        (x O FALSO = x)
    //    NOT ; NOT                  ==>  (nada)   (NO NO x = x)
    // ------------------------------------------------------------------
    private boolean simplificarBooleanos(List<Instruccion> c) {
        boolean cambio = false;
        for (int i = 1; i < c.size(); i++) {
            Instruccion previa = c.get(i - 1);
            Instruccion actual = c.get(i);
            boolean neutroY = actual.op() == OpCode.AND && esPush(previa) && "VERDADERO".equals(previa.argumento());
            boolean neutroO = actual.op() == OpCode.OR && esPush(previa) && "FALSO".equals(previa.argumento());
            boolean dobleNo = actual.op() == OpCode.NOT && previa.op() == OpCode.NOT;
            if (neutroY || neutroO || dobleNo) {
                String antes = texto(c.subList(i - 1, i + 1));
                c.remove(i);
                c.remove(i - 1);
                String regla = neutroY ? "x Y VERDADERO = x" : neutroO ? "x O FALSO = x" : "NO NO x = x";
                registrar("Simplificacion algebraica", actual.regla(), antes, "",
                        "Por la identidad " + regla + ", la operacion no cambia el valor que queda en la pila. "
                                + "Toda condicion produce VERDADERO o FALSO (nunca NULO), asi que la identidad siempre aplica.");
                i = Math.max(0, i - 2);
                cambio = true;
            }
        }
        return cambio;
    }

    // ------------------------------------------------------------------
    // 3. Saltos condicionales con condicion constante
    //    PUSH VERDADERO ; JMPF L   ==>  (nada)    nunca salta
    //    PUSH FALSO ; JMPF L       ==>  JMP L     siempre salta
    // ------------------------------------------------------------------
    private boolean resolverSaltosConstantes(List<Instruccion> c) {
        boolean cambio = false;
        for (int i = 1; i < c.size(); i++) {
            Instruccion salto = c.get(i);
            Instruccion previa = c.get(i - 1);
            if (salto.op() != OpCode.JMPF || !esPush(previa) || !esBooleano(previa.argumento())) continue;

            String antes = texto(c.subList(i - 1, i + 1));
            if (previa.argumento().equals("VERDADERO")) {
                c.remove(i);
                c.remove(i - 1);
                registrar("Salto constante", salto.regla(), antes, "",
                        "La condicion siempre es VERDADERO, el salto nunca se toma: la regla se cumple para todos los pacientes.");
            } else {
                Instruccion jmp = new Instruccion(OpCode.JMP, salto.argumento(), salto.regla());
                reemplazar(c, i - 1, 2, jmp);
                registrar("Salto constante", salto.regla(), antes, jmp.toString(),
                        "La condicion siempre es FALSO, el salto siempre se toma: la regla nunca se cumple.");
            }
            i = Math.max(0, i - 2);
            cambio = true;
        }
        return cambio;
    }

    // ------------------------------------------------------------------
    // 4. Eliminacion de codigo inalcanzable
    //    Lo que sigue a HALT o JMP hasta la siguiente etiqueta usada nunca
    //    se ejecuta. Un JMP a la etiqueta inmediatamente siguiente sobra.
    // ------------------------------------------------------------------
    private boolean eliminarCodigoInalcanzable(List<Instruccion> c) {
        boolean cambio = false;
        Set<String> usadas = etiquetasUsadas(c);
        for (int i = 0; i < c.size(); i++) {
            Instruccion ins = c.get(i);

            if (ins.op() == OpCode.JMP && i + 1 < c.size() && c.get(i + 1).op() == OpCode.LABEL
                    && c.get(i + 1).argumento().equals(ins.argumento())) {
                registrar("Codigo inalcanzable", ins.regla(), ins + "; " + c.get(i + 1), c.get(i + 1).toString(),
                        "Saltar a la instruccion que de todas formas sigue no cambia el flujo.");
                c.remove(i);
                i = Math.max(-1, i - 2);
                cambio = true;
                continue;
            }

            if (ins.op() == OpCode.HALT || ins.op() == OpCode.JMP) {
                int fin = i + 1;
                while (fin < c.size() && !(c.get(fin).op() == OpCode.LABEL && usadas.contains(c.get(fin).argumento()))) {
                    fin++;
                }
                if (fin > i + 1) {
                    List<Instruccion> muerto = c.subList(i + 1, fin);
                    registrar("Codigo inalcanzable", muerto.get(0).regla(), texto(muerto), "",
                            "Despues de " + ins.op() + " la ejecucion no continua en orden y ningun salto llega a "
                                    + "estas instrucciones, por lo que nunca se ejecutan.");
                    muerto.clear();
                    cambio = true;
                    usadas = etiquetasUsadas(c);
                }
            }
        }
        return cambio;
    }

    // ------------------------------------------------------------------
    // 5. Eliminacion de etiquetas que ningun salto referencia
    // ------------------------------------------------------------------
    private boolean eliminarEtiquetasSinUso(List<Instruccion> c) {
        Set<String> usadas = etiquetasUsadas(c);
        boolean cambio = false;
        for (int i = 0; i < c.size(); i++) {
            Instruccion ins = c.get(i);
            if (ins.op() == OpCode.LABEL && !usadas.contains(ins.argumento())) {
                registrar("Etiqueta sin uso", ins.regla(), ins.toString(), "",
                        "Una etiqueta no ejecuta nada; si ningun salto la usa se puede quitar.");
                c.remove(i--);
                cambio = true;
            }
        }
        return cambio;
    }

    // ------------------------------------------------------------------
    // 6. Eliminacion de reglas duplicadas
    //    Si el codigo de la condicion de una regla es identico al de una regla
    //    anterior, la posterior nunca se aplica: cuando la condicion es
    //    VERDADERO ya gano la anterior; cuando es FALSO tampoco se cumple.
    // ------------------------------------------------------------------
    private boolean eliminarReglasDuplicadas(List<Instruccion> c) {
        List<Bloque> bloques = bloquesDeReglas(c);
        for (int j = 1; j < bloques.size(); j++) {
            for (int k = 0; k < j; k++) {
                if (mismaCondicion(c, bloques.get(k), bloques.get(j))) {
                    Bloque b = bloques.get(j);
                    List<Instruccion> eliminado = c.subList(b.inicio, b.fin);
                    registrar("Regla duplicada", b.regla, texto(eliminado), "",
                            "La regla " + b.regla + " evalua exactamente la misma condicion que la regla "
                                    + bloques.get(k).regla + ", que va antes. Como gana la primera regla que se cumple, "
                                    + "la regla " + b.regla + " nunca puede aplicarse.");
                    eliminado.clear();
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 7. Eliminacion de reglas finales iguales al SINO
    //    Si la ultima regla asigna el mismo nivel que el SINO, da igual si se
    //    cumple o no: el resultado es el mismo nivel.
    // ------------------------------------------------------------------
    private boolean eliminarReglasIgualesAlSino(List<Instruccion> c) {
        int n = c.size();
        if (n < 2 || c.get(n - 2).op() != OpCode.SET_GRAVEDAD || c.get(n - 2).regla() != Instruccion.REGLA_SINO) {
            return false;
        }
        String nivelSino = c.get(n - 2).argumento();
        List<Bloque> bloques = bloquesDeReglas(c);
        if (bloques.isEmpty()) return false;
        Bloque ultimo = bloques.get(bloques.size() - 1);
        if (ultimo.fin != n - 2 || !nivelSino.equals(c.get(ultimo.fin - 3).argumento())) return false;

        List<Instruccion> eliminado = c.subList(ultimo.inicio, ultimo.fin);
        registrar("Regla redundante con SINO", ultimo.regla, texto(eliminado), "",
                "La regla " + ultimo.regla + " es la ultima y asigna " + nivelSino + ", igual que el SINO: "
                        + "si se cumple el resultado es " + nivelSino + " y si no se cumple tambien.");
        eliminado.clear();
        return true;
    }

    // ---------------------------------------------------------------- utilidades

    /**
     * Bloque bien formado de una regla: [condicion...] JMPF Lk ; SET_GRAVEDAD g ; HALT ; Lk:
     * {@code inicio} incluido, {@code fin} excluido, {@code salto} = posicion del JMPF.
     */
    private record Bloque(int regla, int inicio, int salto, int fin) {}

    private List<Bloque> bloquesDeReglas(List<Instruccion> c) {
        List<Bloque> bloques = new ArrayList<>();
        int i = 0;
        while (i < c.size()) {
            int regla = c.get(i).regla();
            int inicio = i;
            while (i < c.size() && c.get(i).regla() == regla) i++;
            if (regla == Instruccion.REGLA_SINO) continue;
            int fin = i;
            int largo = fin - inicio;
            if (largo >= 5
                    && c.get(fin - 4).op() == OpCode.JMPF
                    && c.get(fin - 3).op() == OpCode.SET_GRAVEDAD
                    && c.get(fin - 2).op() == OpCode.HALT
                    && c.get(fin - 1).op() == OpCode.LABEL
                    && c.get(fin - 1).argumento().equals(c.get(fin - 4).argumento())) {
                bloques.add(new Bloque(regla, inicio, fin - 4, fin));
            }
        }
        return bloques;
    }

    private static boolean mismaCondicion(List<Instruccion> c, Bloque a, Bloque b) {
        int largoA = a.salto - a.inicio;
        int largoB = b.salto - b.inicio;
        if (largoA != largoB) return false;
        for (int i = 0; i < largoA; i++) {
            if (!c.get(a.inicio + i).mismaOperacion(c.get(b.inicio + i))) return false;
        }
        return true;
    }

    private static Set<String> etiquetasUsadas(List<Instruccion> c) {
        Set<String> usadas = new HashSet<>();
        for (Instruccion ins : c) {
            if (ins.op() == OpCode.JMPF || ins.op() == OpCode.JMP) usadas.add(ins.argumento());
        }
        return usadas;
    }

    private static String evaluar(OpCode op, String a, String b) {
        if (op.esLogicaBinaria()) {
            if (!esBooleano(a) || !esBooleano(b)) return null;
            boolean x = a.equals("VERDADERO");
            boolean y = b.equals("VERDADERO");
            return booleano(op == OpCode.AND ? x && y : x || y);
        }
        if (!esNumero(a) || !esNumero(b)) return null;
        double x = Double.parseDouble(a);
        double y = Double.parseDouble(b);
        return switch (op) {
            case ADD -> Expr.formatearNumero(x + y);
            case SUB -> Expr.formatearNumero(x - y);
            case MUL -> Expr.formatearNumero(x * y);
            case DIV -> y == 0 ? null : Expr.formatearNumero(x / y);
            case GT -> booleano(x > y);
            case GE -> booleano(x >= y);
            case LT -> booleano(x < y);
            case LE -> booleano(x <= y);
            case EQ -> booleano(x == y);
            case NE -> booleano(x != y);
            default -> null;
        };
    }

    private static String booleano(boolean v) {
        return v ? "VERDADERO" : "FALSO";
    }

    private static boolean esPush(Instruccion i) {
        return i.op() == OpCode.PUSH;
    }

    private static boolean esBooleano(String s) {
        return "VERDADERO".equals(s) || "FALSO".equals(s);
    }

    private static boolean esNumero(String s) {
        if (s == null || esBooleano(s)) return false;
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static void reemplazar(List<Instruccion> c, int desde, int cuantas, Instruccion nueva) {
        for (int k = 0; k < cuantas; k++) c.remove(desde);
        c.add(desde, nueva);
    }

    private static String texto(List<Instruccion> fragmento) {
        return fragmento.stream().map(Instruccion::toString).collect(Collectors.joining("; "));
    }

    private void registrar(String tecnica, int regla, String antes, String despues, String justificacion) {
        aplicadas.add(new Optimizacion(tecnica, regla, antes, despues, justificacion));
    }
}
