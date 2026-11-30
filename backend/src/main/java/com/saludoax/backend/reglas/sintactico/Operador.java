package com.saludoax.backend.reglas.sintactico;

/**
 * Operadores del lenguaje, agrupados por categoria para la comprobacion de tipos.
 */
public enum Operador {
    // Logicos: BOOLEANO x BOOLEANO -> BOOLEANO
    Y("Y", Categoria.LOGICO),
    O("O", Categoria.LOGICO),
    NO("NO", Categoria.LOGICO),

    // Relacionales: NUMERO x NUMERO -> BOOLEANO
    MAYOR(">", Categoria.RELACIONAL),
    MAYOR_IGUAL(">=", Categoria.RELACIONAL),
    MENOR("<", Categoria.RELACIONAL),
    MENOR_IGUAL("<=", Categoria.RELACIONAL),
    IGUAL("==", Categoria.RELACIONAL),
    DIFERENTE("!=", Categoria.RELACIONAL),

    // Aritmeticos: NUMERO x NUMERO -> NUMERO
    MAS("+", Categoria.ARITMETICO),
    MENOS("-", Categoria.ARITMETICO),
    POR("*", Categoria.ARITMETICO),
    ENTRE("/", Categoria.ARITMETICO),
    NEGATIVO("-", Categoria.ARITMETICO);

    public enum Categoria { LOGICO, RELACIONAL, ARITMETICO }

    private final String simbolo;
    private final Categoria categoria;

    Operador(String simbolo, Categoria categoria) {
        this.simbolo = simbolo;
        this.categoria = categoria;
    }

    public String simbolo() { return simbolo; }
    public Categoria categoria() { return categoria; }
}
