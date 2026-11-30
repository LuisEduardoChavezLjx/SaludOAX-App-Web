package com.saludoax.backend.reglas.sintactico;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.reglas.ErrorCompilacion;
import com.saludoax.backend.reglas.ErrorCompilacion.Fase;
import com.saludoax.backend.reglas.lexico.TipoToken;
import com.saludoax.backend.reglas.lexico.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Analizador sintactico descendente recursivo. Cada metodo corresponde a una
 * produccion de la gramatica (ver docs/MOTOR_REGLAS.md):
 *
 * <pre>
 * programa    = { SALTO } { regla fin { SALTO } } [ sino fin { SALTO } ] FIN ;
 * regla       = "SI" expresion "ENTONCES" "GRAVEDAD" nivel ;
 * sino        = "SINO" "GRAVEDAD" nivel ;
 * expresion   = conjuncion { "O" conjuncion } ;
 * conjuncion  = negacion { "Y" negacion } ;
 * negacion    = "NO" negacion | comparacion ;
 * comparacion = suma [ oprel suma ] ;
 * suma        = producto { ( "+" | "-" ) producto } ;
 * producto    = unario { ( "*" | "/" ) unario } ;
 * unario      = "-" unario | primario ;
 * primario    = NUMERO | IDENTIFICADOR | "VERDADERO" | "FALSO" | "(" expresion ")" ;
 * oprel       = ">" | ">=" | "<" | "<=" | "==" | "!=" ;
 * nivel       = "LEVE" | "MODERADA" | "URGENTE" ;
 * fin         = SALTO | FIN ;
 * </pre>
 *
 * <p>Recuperacion de errores en modo panico: al encontrar un error se registra,
 * se descartan tokens hasta el siguiente salto de linea y se continua con la
 * siguiente regla. Asi se reportan los errores de todas las lineas a la vez.</p>
 */
public class AnalizadorSintactico {

    /** Se lanza para abandonar la regla actual y sincronizar en el siguiente salto de linea. */
    private static class ErrorSintactico extends RuntimeException {
        ErrorSintactico() { super(null, null, false, false); }
    }

    private final List<Token> tokens;
    private final List<ErrorCompilacion> errores = new ArrayList<>();
    private int pos = 0;

    public AnalizadorSintactico(List<Token> tokens) {
        this.tokens = tokens;
    }

    public List<ErrorCompilacion> getErrores() {
        return errores;
    }

    // programa = { SALTO } { regla fin { SALTO } } [ sino fin { SALTO } ] FIN
    public Programa analizar() {
        List<Programa.Regla> reglas = new ArrayList<>();
        Gravedad porDefecto = null;
        int lineaSino = 0;

        saltarLineasVacias();
        while (!es(TipoToken.FIN)) {
            try {
                if (es(TipoToken.SI)) {
                    if (porDefecto != null) {
                        throw error(actual(), "No puede haber reglas despues de SINO: el SINO debe ser la ultima linea");
                    }
                    reglas.add(regla());
                } else if (es(TipoToken.SINO)) {
                    if (porDefecto != null) {
                        throw error(actual(), "Solo puede haber un SINO (ya se definio en la linea " + lineaSino + ")");
                    }
                    lineaSino = actual().linea();
                    porDefecto = sino();
                } else {
                    throw error(actual(), "Se esperaba SI o SINO al inicio de la linea, se encontro " + describir(actual()));
                }
                finDeLinea();
            } catch (ErrorSintactico e) {
                sincronizar();
            }
            saltarLineasVacias();
        }
        return new Programa(reglas, porDefecto, lineaSino);
    }

    // regla = "SI" expresion "ENTONCES" "GRAVEDAD" nivel
    private Programa.Regla regla() {
        Token si = consumir(TipoToken.SI, "Se esperaba SI");
        if (es(TipoToken.ENTONCES) || es(TipoToken.SALTO_LINEA) || es(TipoToken.FIN)) {
            throw error(actual(), "Falta la condicion despues de SI");
        }
        Expr condicion = expresion();
        consumir(TipoToken.ENTONCES, "Se esperaba ENTONCES despues de la condicion, se encontro " + describir(actual()));
        consumir(TipoToken.GRAVEDAD, "Se esperaba la palabra GRAVEDAD despues de ENTONCES, se encontro " + describir(actual()));
        Gravedad nivel = nivel();
        return new Programa.Regla(condicion, nivel, si.linea());
    }

    // sino = "SINO" "GRAVEDAD" nivel
    private Gravedad sino() {
        consumir(TipoToken.SINO, "Se esperaba SINO");
        consumir(TipoToken.GRAVEDAD, "Se esperaba la palabra GRAVEDAD despues de SINO, se encontro " + describir(actual()));
        return nivel();
    }

    // nivel = "LEVE" | "MODERADA" | "URGENTE"
    private Gravedad nivel() {
        Token t = consumir(TipoToken.NIVEL,
                "Se esperaba un nivel de gravedad (LEVE, MODERADA o URGENTE), se encontro " + describir(actual()));
        return Gravedad.valueOf(t.lexema().toUpperCase(Locale.ROOT));
    }

    // expresion = conjuncion { "O" conjuncion }
    private Expr expresion() {
        Expr izquierda = conjuncion();
        while (es(TipoToken.O)) {
            Token op = avanzar();
            Expr derecha = operandoDespuesDe(op, this::conjuncion);
            izquierda = new Expr.Binaria(Operador.O, izquierda, derecha, op.linea(), op.columna());
        }
        return izquierda;
    }

    // conjuncion = negacion { "Y" negacion }
    private Expr conjuncion() {
        Expr izquierda = negacion();
        while (es(TipoToken.Y)) {
            Token op = avanzar();
            Expr derecha = operandoDespuesDe(op, this::negacion);
            izquierda = new Expr.Binaria(Operador.Y, izquierda, derecha, op.linea(), op.columna());
        }
        return izquierda;
    }

    // negacion = "NO" negacion | comparacion
    private Expr negacion() {
        if (es(TipoToken.NO)) {
            Token op = avanzar();
            Expr operando = operandoDespuesDe(op, this::negacion);
            return new Expr.Unaria(Operador.NO, operando, op.linea(), op.columna());
        }
        return comparacion();
    }

    // comparacion = suma [ oprel suma ]
    private Expr comparacion() {
        Expr izquierda = suma();
        Operador op = operadorRelacional(actual().tipo());
        if (op != null) {
            Token t = avanzar();
            Expr derecha = operandoDespuesDe(t, this::suma);
            if (operadorRelacional(actual().tipo()) != null) {
                throw error(actual(), "No se pueden encadenar comparaciones como 'a < b < c'; separalas con Y");
            }
            return new Expr.Binaria(op, izquierda, derecha, t.linea(), t.columna());
        }
        return izquierda;
    }

    // suma = producto { ( "+" | "-" ) producto }
    private Expr suma() {
        Expr izquierda = producto();
        while (es(TipoToken.MAS) || es(TipoToken.MENOS)) {
            Token t = avanzar();
            Operador op = t.tipo() == TipoToken.MAS ? Operador.MAS : Operador.MENOS;
            Expr derecha = operandoDespuesDe(t, this::producto);
            izquierda = new Expr.Binaria(op, izquierda, derecha, t.linea(), t.columna());
        }
        return izquierda;
    }

    // producto = unario { ( "*" | "/" ) unario }
    private Expr producto() {
        Expr izquierda = unario();
        while (es(TipoToken.POR) || es(TipoToken.ENTRE)) {
            Token t = avanzar();
            Operador op = t.tipo() == TipoToken.POR ? Operador.POR : Operador.ENTRE;
            Expr derecha = operandoDespuesDe(t, this::unario);
            izquierda = new Expr.Binaria(op, izquierda, derecha, t.linea(), t.columna());
        }
        return izquierda;
    }

    // unario = "-" unario | primario
    private Expr unario() {
        if (es(TipoToken.MENOS)) {
            Token t = avanzar();
            Expr operando = operandoDespuesDe(t, this::unario);
            return new Expr.Unaria(Operador.NEGATIVO, operando, t.linea(), t.columna());
        }
        return primario();
    }

    // primario = NUMERO | IDENTIFICADOR | "VERDADERO" | "FALSO" | "(" expresion ")"
    private Expr primario() {
        Token t = actual();
        switch (t.tipo()) {
            case NUMERO -> {
                avanzar();
                return new Expr.Numero(Double.parseDouble(t.lexema()), t.linea(), t.columna());
            }
            case IDENTIFICADOR -> {
                avanzar();
                return new Expr.Variable(t.lexema(), t.linea(), t.columna());
            }
            case VERDADERO, FALSO -> {
                avanzar();
                return new Expr.Booleano(t.tipo() == TipoToken.VERDADERO, t.linea(), t.columna());
            }
            case PAR_IZQ -> {
                avanzar();
                if (es(TipoToken.PAR_DER)) {
                    throw error(actual(), "Los parentesis estan vacios");
                }
                Expr interior = expresion();
                consumir(TipoToken.PAR_DER,
                        "Falta cerrar el parentesis abierto en la columna " + t.columna() + ", se encontro " + describir(actual()));
                return interior;
            }
            case NIVEL -> throw error(t, "El nivel " + t.lexema() + " solo puede ir despues de GRAVEDAD, no dentro de una condicion");
            default -> throw error(t, "Se esperaba un numero, una variable o '(', se encontro " + describir(t));
        }
    }

    // ---------------------------------------------------------------- utilidades

    private Expr operandoDespuesDe(Token operador, java.util.function.Supplier<Expr> produccion) {
        TipoToken siguiente = actual().tipo();
        if (siguiente == TipoToken.SALTO_LINEA || siguiente == TipoToken.FIN
                || siguiente == TipoToken.ENTONCES || siguiente == TipoToken.PAR_DER) {
            throw error(actual(), "Falta el operando despues de '" + operador.lexema() + "'");
        }
        return produccion.get();
    }

    private static Operador operadorRelacional(TipoToken tipo) {
        return switch (tipo) {
            case MAYOR -> Operador.MAYOR;
            case MAYOR_IGUAL -> Operador.MAYOR_IGUAL;
            case MENOR -> Operador.MENOR;
            case MENOR_IGUAL -> Operador.MENOR_IGUAL;
            case IGUAL -> Operador.IGUAL;
            case DIFERENTE -> Operador.DIFERENTE;
            default -> null;
        };
    }

    private void finDeLinea() {
        if (es(TipoToken.SALTO_LINEA)) {
            avanzar();
        } else if (!es(TipoToken.FIN)) {
            throw error(actual(), "Se esperaba fin de linea despues de la regla, se encontro " + describir(actual()));
        }
    }

    private void saltarLineasVacias() {
        while (es(TipoToken.SALTO_LINEA)) avanzar();
    }

    /** Modo panico: descarta tokens hasta el siguiente salto de linea. */
    private void sincronizar() {
        while (!es(TipoToken.SALTO_LINEA) && !es(TipoToken.FIN)) avanzar();
    }

    private Token consumir(TipoToken tipo, String mensaje) {
        if (es(tipo)) return avanzar();
        throw error(actual(), mensaje);
    }

    private ErrorSintactico error(Token t, String mensaje) {
        errores.add(new ErrorCompilacion(Fase.SINTACTICO, t.linea(), t.columna(), mensaje));
        return new ErrorSintactico();
    }

    private boolean es(TipoToken tipo) {
        return actual().tipo() == tipo;
    }

    private Token actual() {
        return tokens.get(Math.min(pos, tokens.size() - 1));
    }

    private Token avanzar() {
        Token t = actual();
        if (pos < tokens.size() - 1) pos++;
        return t;
    }

    private static String describir(Token t) {
        return switch (t.tipo()) {
            case FIN -> "el fin de las reglas";
            case SALTO_LINEA -> "el fin de la linea";
            default -> "'" + t.lexema() + "'";
        };
    }
}
