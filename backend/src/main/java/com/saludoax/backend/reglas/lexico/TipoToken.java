package com.saludoax.backend.reglas.lexico;

/**
 * Categorias lexicas del lenguaje de reglas de triage.
 */
public enum TipoToken {
    // Palabras reservadas
    SI,
    ENTONCES,
    SINO,
    GRAVEDAD,
    Y,
    O,
    NO,
    VERDADERO,
    FALSO,
    NIVEL,          // LEVE | MODERADA | URGENTE

    // Identificadores y literales
    IDENTIFICADOR,  // letra { letra | digito | '_' }
    NUMERO,         // digito+ [ '.' digito+ ]

    // Operadores relacionales
    MAYOR,          // >
    MAYOR_IGUAL,    // >=
    MENOR,          // <
    MENOR_IGUAL,    // <=
    IGUAL,          // ==
    DIFERENTE,      // !=

    // Operadores aritmeticos
    MAS,            // +
    MENOS,          // -
    POR,            // *
    ENTRE,          // /

    // Delimitadores
    PAR_IZQ,        // (
    PAR_DER,        // )
    SALTO_LINEA,
    FIN
}
