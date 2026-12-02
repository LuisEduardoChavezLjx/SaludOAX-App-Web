package com.saludoax.backend.reglas.lexico;

import com.saludoax.backend.reglas.ErrorCompilacion;
import com.saludoax.backend.reglas.ErrorCompilacion.Fase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Analizador lexico implementado como un automata finito determinista (AFD).
 *
 * <p>El automata lee la fuente caracter por caracter. Cada vez que llega a un
 * estado de aceptacion y el siguiente caracter ya no tiene transicion, emite
 * el token correspondiente y regresa al estado inicial (regla del lexema mas
 * largo). Los estados y transiciones estan documentados en docs/MOTOR_REGLAS.md.</p>
 *
 * <pre>
 *   Q0 INICIO      : estado inicial
 *   Q1 IDENT       : letra|_ (letra|digito|_)*          [acepta]
 *   Q2 ENTERO      : digito+                             [acepta]
 *   Q3 PUNTO       : digito+ '.'                         (no acepta)
 *   Q4 DECIMAL     : digito+ '.' digito+                 [acepta]
 *   Q5 MAYOR       : '>'                                 [acepta]
 *   Q6 MENOR       : '<'                                 [acepta]
 *   Q7 ASIGNA      : '='                                 (no acepta, espera '=')
 *   Q8 ADMIRACION  : '!'                                 (no acepta, espera '=')
 *   Q9 COMENTARIO  : '#' ... hasta fin de linea          (se descarta)
 * </pre>
 *
 * Los errores no detienen el analisis: se registran y el automata continua
 * con el siguiente caracter, para reportar todos los errores de una vez.
 */
public class AnalizadorLexico {

    private enum Estado { INICIO, IDENT, ENTERO, PUNTO, DECIMAL, MAYOR, MENOR, ASIGNA, ADMIRACION, COMENTARIO }

    private static final Map<String, TipoToken> PALABRAS_RESERVADAS = Map.ofEntries(
            Map.entry("SI", TipoToken.SI),
            Map.entry("ENTONCES", TipoToken.ENTONCES),
            Map.entry("SINO", TipoToken.SINO),
            Map.entry("GRAVEDAD", TipoToken.GRAVEDAD),
            Map.entry("Y", TipoToken.Y),
            Map.entry("O", TipoToken.O),
            Map.entry("NO", TipoToken.NO),
            Map.entry("VERDADERO", TipoToken.VERDADERO),
            Map.entry("FALSO", TipoToken.FALSO),
            Map.entry("LEVE", TipoToken.NIVEL),
            Map.entry("MODERADA", TipoToken.NIVEL),
            Map.entry("URGENTE", TipoToken.NIVEL)
    );

    private final String fuente;
    private final List<Token> tokens = new ArrayList<>();
    private final List<ErrorCompilacion> errores = new ArrayList<>();

    private int pos = 0;
    private int linea = 1;
    private int columna = 1;

    // Inicio del lexema en curso
    private int inicio;
    private int lineaInicio;
    private int columnaInicio;

    public AnalizadorLexico(String fuente) {
        this.fuente = fuente == null ? "" : fuente.replace("\r\n", "\n").replace('\r', '\n');
    }

    public List<Token> analizar() {
        Estado estado = Estado.INICIO;

        while (true) {
            char c = actual();      // '\0' marca el fin de la entrada
            boolean fin = pos >= fuente.length();

            switch (estado) {
                case INICIO -> {
                    if (fin) {
                        tokens.add(new Token(TipoToken.FIN, "", linea, columna));
                        return tokens;
                    }
                    marcarInicio();
                    if (c == ' ' || c == '\t') {
                        avanzar();
                    } else if (c == '\n') {
                        avanzar();
                        emitir(TipoToken.SALTO_LINEA);
                    } else if (esLetra(c)) {
                        avanzar();
                        estado = Estado.IDENT;
                    } else if (esDigito(c)) {
                        avanzar();
                        estado = Estado.ENTERO;
                    } else if (c == '>') {
                        avanzar();
                        estado = Estado.MAYOR;
                    } else if (c == '<') {
                        avanzar();
                        estado = Estado.MENOR;
                    } else if (c == '=') {
                        avanzar();
                        estado = Estado.ASIGNA;
                    } else if (c == '!') {
                        avanzar();
                        estado = Estado.ADMIRACION;
                    } else if (c == '#') {
                        avanzar();
                        estado = Estado.COMENTARIO;
                    } else if (c == '+') {
                        avanzar();
                        emitir(TipoToken.MAS);
                    } else if (c == '-') {
                        avanzar();
                        emitir(TipoToken.MENOS);
                    } else if (c == '*') {
                        avanzar();
                        emitir(TipoToken.POR);
                    } else if (c == '/') {
                        avanzar();
                        emitir(TipoToken.ENTRE);
                    } else if (c == '(') {
                        avanzar();
                        emitir(TipoToken.PAR_IZQ);
                    } else if (c == ')') {
                        avanzar();
                        emitir(TipoToken.PAR_DER);
                    } else {
                        error("Caracter '" + c + "' no reconocido");
                        avanzar();
                    }
                }
                case IDENT -> {
                    if (!fin && (esLetra(c) || esDigito(c))) {
                        avanzar();
                    } else {
                        emitirIdentificadorOPalabraReservada();
                        estado = Estado.INICIO;
                    }
                }
                case ENTERO -> {
                    if (!fin && esDigito(c)) {
                        avanzar();
                    } else if (!fin && c == '.') {
                        avanzar();
                        estado = Estado.PUNTO;
                    } else if (!fin && esLetra(c)) {
                        // "65años" o "12abc": un numero pegado a letras no es un token valido
                        while (pos < fuente.length() && (esLetra(actual()) || esDigito(actual()))) avanzar();
                        error("Numero mal formado '" + lexemaActual() + "'");
                        estado = Estado.INICIO;
                    } else {
                        emitir(TipoToken.NUMERO);
                        estado = Estado.INICIO;
                    }
                }
                case PUNTO -> {
                    if (!fin && esDigito(c)) {
                        avanzar();
                        estado = Estado.DECIMAL;
                    } else {
                        error("Numero mal formado '" + lexemaActual() + "': se esperaba un digito despues del punto");
                        estado = Estado.INICIO;
                    }
                }
                case DECIMAL -> {
                    if (!fin && esDigito(c)) {
                        avanzar();
                    } else if (!fin && c == '.') {
                        avanzar();
                        error("Numero mal formado '" + lexemaActual() + "': tiene mas de un punto decimal");
                        estado = Estado.INICIO;
                    } else {
                        emitir(TipoToken.NUMERO);
                        estado = Estado.INICIO;
                    }
                }
                case MAYOR -> {
                    if (!fin && c == '=') {
                        avanzar();
                        emitir(TipoToken.MAYOR_IGUAL);
                    } else {
                        emitir(TipoToken.MAYOR);
                    }
                    estado = Estado.INICIO;
                }
                case MENOR -> {
                    if (!fin && c == '=') {
                        avanzar();
                        emitir(TipoToken.MENOR_IGUAL);
                    } else {
                        emitir(TipoToken.MENOR);
                    }
                    estado = Estado.INICIO;
                }
                case ASIGNA -> {
                    if (!fin && c == '=') {
                        avanzar();
                        emitir(TipoToken.IGUAL);
                    } else {
                        error("Operador '=' incompleto: para comparar usa '=='");
                    }
                    estado = Estado.INICIO;
                }
                case ADMIRACION -> {
                    if (!fin && c == '=') {
                        avanzar();
                        emitir(TipoToken.DIFERENTE);
                    } else {
                        error("Caracter '!' no reconocido: para 'diferente de' usa '!='");
                    }
                    estado = Estado.INICIO;
                }
                case COMENTARIO -> {
                    if (fin || c == '\n') {
                        estado = Estado.INICIO;   // el salto de linea se procesa en INICIO
                    } else {
                        avanzar();
                    }
                }
            }
        }
    }

    public List<ErrorCompilacion> getErrores() {
        return errores;
    }

    // ---------------------------------------------------------------- utilidades

    private void emitirIdentificadorOPalabraReservada() {
        String lexema = lexemaActual();
        TipoToken reservada = PALABRAS_RESERVADAS.get(lexema.toUpperCase(Locale.ROOT));
        emitir(reservada != null ? reservada : TipoToken.IDENTIFICADOR);
    }

    private void emitir(TipoToken tipo) {
        tokens.add(new Token(tipo, lexemaActual(), lineaInicio, columnaInicio));
    }

    private void error(String mensaje) {
        errores.add(new ErrorCompilacion(Fase.LEXICO, lineaInicio, columnaInicio, mensaje));
    }

    private void marcarInicio() {
        inicio = pos;
        lineaInicio = linea;
        columnaInicio = columna;
    }

    private String lexemaActual() {
        return fuente.substring(inicio, pos);
    }

    private char actual() {
        return pos < fuente.length() ? fuente.charAt(pos) : '\0';
    }

    private void avanzar() {
        if (fuente.charAt(pos) == '\n') {
            linea++;
            columna = 1;
        } else {
            columna++;
        }
        pos++;
    }

    private static boolean esLetra(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean esDigito(char c) {
        return c >= '0' && c <= '9';
    }
}
