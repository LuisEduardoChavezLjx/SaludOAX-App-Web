package com.saludoax.backend.reglas.semantico;

import com.saludoax.backend.reglas.ErrorCompilacion;
import com.saludoax.backend.reglas.ErrorCompilacion.Fase;
import com.saludoax.backend.reglas.semantico.TablaSimbolos.Simbolo;
import com.saludoax.backend.reglas.semantico.TablaSimbolos.Tipo;
import com.saludoax.backend.reglas.sintactico.Expr;
import com.saludoax.backend.reglas.sintactico.Operador;
import com.saludoax.backend.reglas.sintactico.Programa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Analisis semantico: comprueba que las reglas tengan sentido en el contexto
 * clinico de la aplicacion, aunque sean sintacticamente correctas.
 *
 * <ul>
 *   <li><b>Errores</b> (impiden guardar): variable no declarada en la tabla de
 *       simbolos, tipos incompatibles (comparar un booleano con un numero,
 *       usar un numero como condicion), division entre cero.</li>
 *   <li><b>Advertencias</b> (permiten guardar): comparaciones que por el rango
 *       clinico de la variable siempre o nunca se cumplen, condiciones
 *       repetidas, ausencia de SINO.</li>
 * </ul>
 *
 * <p>Ademas registra las acciones semanticas ejecutadas sobre cada regla
 * (verificar variable, verificar tipos, construir la instruccion interna).</p>
 */
public class AnalizadorSemantico {

    private final TablaSimbolos tabla;
    private final List<ErrorCompilacion> errores = new ArrayList<>();
    private final List<ErrorCompilacion> advertencias = new ArrayList<>();
    private final List<String> acciones = new ArrayList<>();

    public AnalizadorSemantico(TablaSimbolos tabla) {
        this.tabla = tabla;
    }

    public void analizar(Programa programa) {
        Map<String, Integer> condicionesVistas = new HashMap<>();
        int numero = 0;

        for (Programa.Regla regla : programa.reglas()) {
            numero++;
            acciones.add("Regla " + numero + " (linea " + regla.linea() + "):");
            int erroresAntes = errores.size();

            Tipo tipo = tipoDe(regla.condicion());
            if (tipo == Tipo.NUMERO) {
                Expr c = regla.condicion();
                error(c, "La condicion '" + Expr.aTexto(c) + "' es un numero; debe ser una comparacion "
                        + "que resulte verdadera o falsa (por ejemplo: edad >= 65)");
            } else if (tipo == Tipo.BOOLEANO) {
                acciones.add("  verificarTipo(condicion) = BOOLEANO");
            }

            String clave = Expr.aTexto(regla.condicion());
            Integer lineaPrevia = condicionesVistas.putIfAbsent(clave, regla.linea());
            if (lineaPrevia != null) {
                advertencia(regla.condicion(), "Esta condicion ya aparece en la linea " + lineaPrevia
                        + "; como gana la primera regla que se cumple, esta nunca se aplicara");
            }

            if (errores.size() == erroresAntes) {
                acciones.add("  construirRegla(tipo=REGLA_TRIAGE, condicion=" + clave + ", nivel=" + regla.nivel() + ")");
            }
        }

        if (programa.porDefecto() == null) {
            advertencias.add(new ErrorCompilacion(Fase.SEMANTICO, 1, 1,
                    "No hay SINO: si ninguna regla se cumple se usara GRAVEDAD LEVE"));
            acciones.add("Nivel por defecto: LEVE (implicito)");
        } else {
            acciones.add("Nivel por defecto: " + programa.porDefecto() + " (SINO, linea " + programa.lineaSino() + ")");
        }
    }

    /**
     * Calcula el tipo de una expresion y reporta los errores encontrados.
     * Devuelve {@code null} si la expresion tiene un error de tipos, para no
     * reportar errores en cascada.
     */
    private Tipo tipoDe(Expr expr) {
        return switch (expr) {
            case Expr.Numero n -> Tipo.NUMERO;
            case Expr.Booleano b -> Tipo.BOOLEANO;
            case Expr.Variable v -> tipoDeVariable(v);
            case Expr.Unaria u -> tipoDeUnaria(u);
            case Expr.Binaria b -> tipoDeBinaria(b);
        };
    }

    private Tipo tipoDeVariable(Expr.Variable v) {
        Simbolo s = tabla.buscar(v.nombre());
        if (s == null) {
            String sugerencia = tabla.sugerir(v.nombre());
            error(v, "La variable '" + v.nombre() + "' no existe en la tabla de simbolos"
                    + (sugerencia != null ? ". Quisiste decir '" + sugerencia + "'?" : ". Variables disponibles: " + nombresDisponibles()));
            return null;
        }
        tabla.registrarUso(s.nombre());
        acciones.add("  verificarVariable(\"" + s.nombre() + "\") = " + s.tipo() + " en " + s.unidad());
        return s.tipo();
    }

    private Tipo tipoDeUnaria(Expr.Unaria u) {
        Tipo operando = tipoDe(u.operando());
        if (operando == null) return null;
        if (u.operador() == Operador.NO) {
            if (operando != Tipo.BOOLEANO) {
                error(u, "NO solo se puede aplicar a una condicion, pero '" + Expr.aTexto(u.operando()) + "' es un numero");
                return null;
            }
            return Tipo.BOOLEANO;
        }
        if (operando != Tipo.NUMERO) {
            error(u, "El signo '-' solo se puede aplicar a numeros");
            return null;
        }
        return Tipo.NUMERO;
    }

    private Tipo tipoDeBinaria(Expr.Binaria b) {
        Tipo izq = tipoDe(b.izquierda());
        Tipo der = tipoDe(b.derecha());
        if (izq == null || der == null) return null;

        String op = b.operador().simbolo();
        switch (b.operador().categoria()) {
            case LOGICO -> {
                if (izq != Tipo.BOOLEANO || der != Tipo.BOOLEANO) {
                    Expr culpable = izq != Tipo.BOOLEANO ? b.izquierda() : b.derecha();
                    String ejemplo = culpable instanceof Expr.Numero ? "edad >= 65" : Expr.aTexto(culpable) + " >= 100";
                    error(b, "'" + op + "' une dos condiciones, pero '" + Expr.aTexto(culpable)
                            + "' es un numero. Usa una comparacion, por ejemplo " + ejemplo);
                    return null;
                }
                acciones.add("  verificarOperacion(" + op + ", BOOLEANO, BOOLEANO) = BOOLEANO");
                return Tipo.BOOLEANO;
            }
            case RELACIONAL -> {
                if (izq != Tipo.NUMERO || der != Tipo.NUMERO) {
                    error(b, "La comparacion '" + op + "' requiere dos numeros, se recibio "
                            + izq + " " + op + " " + der);
                    return null;
                }
                acciones.add("  verificarOperacion(" + op + ", NUMERO, NUMERO) = BOOLEANO");
                revisarRango(b);
                return Tipo.BOOLEANO;
            }
            case ARITMETICO -> {
                if (izq != Tipo.NUMERO || der != Tipo.NUMERO) {
                    error(b, "La operacion '" + op + "' requiere dos numeros");
                    return null;
                }
                if (b.operador() == Operador.ENTRE && b.derecha() instanceof Expr.Numero n && n.valor() == 0) {
                    error(b.derecha(), "Division entre cero");
                    return null;
                }
                acciones.add("  verificarOperacion(" + op + ", NUMERO, NUMERO) = NUMERO");
                return Tipo.NUMERO;
            }
        }
        return null;
    }

    /**
     * Si se compara una variable con una constante fuera de su rango clinico,
     * la comparacion siempre (o nunca) se cumple: casi seguro es un error de
     * captura (por ejemplo 1800 en vez de 180).
     */
    private void revisarRango(Expr.Binaria b) {
        Expr.Variable var;
        double constante;
        Operador op = b.operador();
        if (b.izquierda() instanceof Expr.Variable v && b.derecha() instanceof Expr.Numero n) {
            var = v;
            constante = n.valor();
        } else if (b.izquierda() instanceof Expr.Numero n && b.derecha() instanceof Expr.Variable v) {
            var = v;
            constante = n.valor();
            op = invertir(op);
        } else {
            return;
        }
        Simbolo s = tabla.buscar(var.nombre());
        if (s == null) return;

        double min = s.minimo();
        double max = s.maximo();
        Boolean resultado = switch (op) {
            case MAYOR -> constante >= max ? Boolean.FALSE : constante < min ? Boolean.TRUE : null;
            case MAYOR_IGUAL -> constante > max ? Boolean.FALSE : constante <= min ? Boolean.TRUE : null;
            case MENOR -> constante <= min ? Boolean.FALSE : constante > max ? Boolean.TRUE : null;
            case MENOR_IGUAL -> constante < min ? Boolean.FALSE : constante >= max ? Boolean.TRUE : null;
            case IGUAL -> (constante < min || constante > max) ? Boolean.FALSE : null;
            case DIFERENTE -> (constante < min || constante > max) ? Boolean.TRUE : null;
            default -> null;
        };
        if (resultado != null) {
            advertencia(b, "'" + Expr.aTexto(b) + "' " + (resultado ? "siempre" : "nunca")
                    + " se cumple: el rango posible de " + s.nombre() + " es "
                    + Expr.formatearNumero(min) + " a " + Expr.formatearNumero(max) + " " + s.unidad());
        }
    }

    private static Operador invertir(Operador op) {
        return switch (op) {
            case MAYOR -> Operador.MENOR;
            case MAYOR_IGUAL -> Operador.MENOR_IGUAL;
            case MENOR -> Operador.MAYOR;
            case MENOR_IGUAL -> Operador.MAYOR_IGUAL;
            default -> op;
        };
    }

    private String nombresDisponibles() {
        return String.join(", ", tabla.simbolos().stream().map(Simbolo::nombre).toList());
    }

    private void error(Expr e, String mensaje) {
        errores.add(new ErrorCompilacion(Fase.SEMANTICO, e.linea(), e.columna(), mensaje));
    }

    private void advertencia(Expr e, String mensaje) {
        advertencias.add(new ErrorCompilacion(Fase.SEMANTICO, e.linea(), e.columna(), mensaje));
    }

    public List<ErrorCompilacion> getErrores() { return errores; }
    public List<ErrorCompilacion> getAdvertencias() { return advertencias; }
    public List<String> getAcciones() { return acciones; }
}
