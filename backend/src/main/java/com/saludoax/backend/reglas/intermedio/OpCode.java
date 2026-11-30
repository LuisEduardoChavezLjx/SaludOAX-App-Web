package com.saludoax.backend.reglas.intermedio;

/**
 * Conjunto de instrucciones intermedias. Es un codigo para una maquina de pila:
 * los operandos se apilan y cada operacion toma sus argumentos del tope.
 */
public enum OpCode {
    LOAD("Apila el valor de una variable clinica (o NULO si no se registro)"),
    PUSH("Apila una constante numerica o booleana"),

    ADD("Desapila b, a y apila a + b"),
    SUB("Desapila b, a y apila a - b"),
    MUL("Desapila b, a y apila a * b"),
    DIV("Desapila b, a y apila a / b"),
    NEG("Desapila a y apila -a"),

    GT("Desapila b, a y apila a > b"),
    GE("Desapila b, a y apila a >= b"),
    LT("Desapila b, a y apila a < b"),
    LE("Desapila b, a y apila a <= b"),
    EQ("Desapila b, a y apila a == b"),
    NE("Desapila b, a y apila a != b"),

    AND("Desapila b, a y apila a Y b"),
    OR("Desapila b, a y apila a O b"),
    NOT("Desapila a y apila NO a"),

    JMPF("Desapila una condicion; si es FALSO salta a la etiqueta"),
    JMP("Salta incondicionalmente a la etiqueta"),
    LABEL("Marca una posicion destino de salto"),
    SET_GRAVEDAD("Fija el nivel de gravedad del resultado"),
    HALT("Termina la ejecucion");

    private final String descripcion;

    OpCode(String descripcion) {
        this.descripcion = descripcion;
    }

    public String descripcion() {
        return descripcion;
    }

    public boolean esAritmetica() {
        return this == ADD || this == SUB || this == MUL || this == DIV;
    }

    public boolean esRelacional() {
        return this == GT || this == GE || this == LT || this == LE || this == EQ || this == NE;
    }

    public boolean esLogicaBinaria() {
        return this == AND || this == OR;
    }
}
