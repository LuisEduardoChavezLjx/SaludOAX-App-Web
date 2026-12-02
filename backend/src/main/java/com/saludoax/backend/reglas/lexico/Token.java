package com.saludoax.backend.reglas.lexico;

/**
 * Unidad lexica reconocida por el analizador.
 *
 * @param tipo    categoria lexica
 * @param lexema  texto original tal como aparece en la fuente
 * @param linea   linea donde empieza (desde 1)
 * @param columna columna donde empieza (desde 1)
 */
public record Token(TipoToken tipo, String lexema, int linea, int columna) {

    @Override
    public String toString() {
        return tipo + "('" + lexema.replace("\n", "\\n") + "') " + linea + ":" + columna;
    }
}
