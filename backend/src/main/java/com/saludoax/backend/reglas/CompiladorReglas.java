package com.saludoax.backend.reglas;

import com.saludoax.backend.reglas.intermedio.GeneradorCodigo;
import com.saludoax.backend.reglas.intermedio.Instruccion;
import com.saludoax.backend.reglas.lexico.AnalizadorLexico;
import com.saludoax.backend.reglas.lexico.TipoToken;
import com.saludoax.backend.reglas.lexico.Token;
import com.saludoax.backend.reglas.optimizacion.Optimizador;
import com.saludoax.backend.reglas.semantico.AnalizadorSemantico;
import com.saludoax.backend.reglas.semantico.TablaSimbolos;
import com.saludoax.backend.reglas.sintactico.AnalizadorSintactico;
import com.saludoax.backend.reglas.sintactico.Expr;
import com.saludoax.backend.reglas.sintactico.Operador;
import com.saludoax.backend.reglas.sintactico.Programa;

import java.util.ArrayList;
import java.util.List;

/**
 * Punto de entrada del motor. Encadena las fases:
 *
 * <pre>
 *  fuente -> [lexico] -> tokens -> [sintactico] -> AST -> [semantico] -> AST validado
 *         -> [generacion] -> codigo intermedio -> [optimizacion] -> codigo optimizado
 * </pre>
 *
 * Si una fase encuentra errores, las siguientes no se ejecutan, porque sus
 * mensajes partirian de una entrada incorrecta y solo confundirian.
 */
public class CompiladorReglas {

    /** Nodo del AST en forma generica, para dibujarlo como arbol en la interfaz. */
    public record NodoArbol(String etiqueta, List<NodoArbol> hijos) {
        public NodoArbol(String etiqueta) { this(etiqueta, List.of()); }
    }

    /** Resultado de todas las fases; se serializa tal cual hacia el frontend. */
    public record Resultado(
            boolean exitoso,
            String faseAlcanzada,
            List<Token> tokens,
            List<ErrorCompilacion> errores,
            List<ErrorCompilacion> advertencias,
            NodoArbol arbol,
            String arbolTexto,
            List<TablaSimbolos.EntradaTabla> tablaSimbolos,
            List<String> accionesSemanticas,
            List<Instruccion> codigoIntermedio,
            List<Instruccion> codigoOptimizado,
            List<Optimizador.Optimizacion> optimizaciones
    ) {}

    public Resultado compilar(String fuente) {
        TablaSimbolos tabla = new TablaSimbolos();

        // 1. Analisis lexico
        AnalizadorLexico lexico = new AnalizadorLexico(fuente);
        List<Token> tokens = lexico.analizar();
        List<Token> tokensVisibles = tokens.stream()
                .filter(t -> t.tipo() != TipoToken.FIN)
                .toList();
        if (!lexico.getErrores().isEmpty()) {
            return fallo("LEXICO", tokensVisibles, lexico.getErrores(), null, tabla, List.of());
        }

        // 2. Analisis sintactico
        AnalizadorSintactico sintactico = new AnalizadorSintactico(tokens);
        Programa programa = sintactico.analizar();
        if (!sintactico.getErrores().isEmpty()) {
            return fallo("SINTACTICO", tokensVisibles, sintactico.getErrores(), null, tabla, List.of());
        }
        if (programa.reglas().isEmpty() && programa.porDefecto() == null) {
            return fallo("SINTACTICO", tokensVisibles,
                    List.of(new ErrorCompilacion(ErrorCompilacion.Fase.SINTACTICO, 1, 1,
                            "No hay reglas: escribe al menos una linea SI ... o un SINO")),
                    null, tabla, List.of());
        }

        // 3. Analisis semantico
        AnalizadorSemantico semantico = new AnalizadorSemantico(tabla);
        semantico.analizar(programa);
        if (!semantico.getErrores().isEmpty()) {
            return fallo("SEMANTICO", tokensVisibles, semantico.getErrores(), programa, tabla, semantico.getAcciones());
        }

        // 4. Generacion de codigo intermedio
        List<Instruccion> intermedio = new GeneradorCodigo().generar(programa);

        // 5. Optimizacion
        Optimizador optimizador = new Optimizador();
        List<Instruccion> optimizado = optimizador.optimizar(intermedio);

        return new Resultado(true, "OPTIMIZACION", tokensVisibles, List.of(), semantico.getAdvertencias(),
                arbol(programa), programa.aTexto(), tabla.entradas(), semantico.getAcciones(),
                intermedio, optimizado, optimizador.getAplicadas());
    }

    private Resultado fallo(String fase, List<Token> tokens, List<ErrorCompilacion> errores,
                            Programa programa, TablaSimbolos tabla, List<String> acciones) {
        return new Resultado(false, fase, tokens, new ArrayList<>(errores), List.of(),
                programa != null ? arbol(programa) : null,
                programa != null ? programa.aTexto() : null,
                tabla.entradas(), acciones, List.of(), List.of(), List.of());
    }

    // ---------------------------------------------------------------- arbol para la interfaz

    private static NodoArbol arbol(Programa p) {
        List<NodoArbol> hijos = new ArrayList<>();
        int n = 0;
        for (Programa.Regla r : p.reglas()) {
            n++;
            hijos.add(new NodoArbol("Regla " + n + " (linea " + r.linea() + ")", List.of(
                    new NodoArbol("SI", List.of(nodo(r.condicion()))),
                    new NodoArbol("ENTONCES GRAVEDAD " + r.nivel())
            )));
        }
        hijos.add(new NodoArbol("SINO GRAVEDAD " + (p.porDefecto() != null ? p.porDefecto() + "" : "LEVE (implicito)")));
        return new NodoArbol("Programa", hijos);
    }

    private static NodoArbol nodo(Expr e) {
        return switch (e) {
            case Expr.Numero num -> new NodoArbol(Expr.formatearNumero(num.valor()));
            case Expr.Booleano b -> new NodoArbol(b.valor() ? "VERDADERO" : "FALSO");
            case Expr.Variable v -> new NodoArbol(v.nombre());
            case Expr.Unaria u -> new NodoArbol(u.operador() == Operador.NO ? "NO" : "-", List.of(nodo(u.operando())));
            case Expr.Binaria b -> new NodoArbol(b.operador().simbolo(), List.of(nodo(b.izquierda()), nodo(b.derecha())));
        };
    }
}
