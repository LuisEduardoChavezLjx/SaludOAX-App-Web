package com.saludoax.backend.reglas.sintactico;

import com.saludoax.backend.model.Gravedad;

import java.util.List;

/**
 * Raiz del AST: una lista ordenada de reglas y el nivel por defecto (SINO).
 *
 * <p>Semantica: las reglas se evaluan de arriba hacia abajo y gana la primera
 * cuya condicion sea verdadera. Si ninguna se cumple se aplica {@code porDefecto}.</p>
 *
 * @param reglas     reglas en el orden en que aparecen en la fuente
 * @param porDefecto nivel del SINO, o {@code null} si el usuario no lo escribio
 * @param lineaSino  linea del SINO (0 si no existe)
 */
public record Programa(List<Regla> reglas, Gravedad porDefecto, int lineaSino) {

    /**
     * @param condicion expresion booleana que activa la regla
     * @param nivel     gravedad que asigna si la condicion se cumple
     * @param linea     linea de la fuente donde empieza la regla
     */
    public record Regla(Expr condicion, Gravedad nivel, int linea) {}

    /** Texto legible del arbol, una regla por linea, para mostrarlo en la interfaz. */
    public String aTexto() {
        StringBuilder sb = new StringBuilder();
        for (Regla r : reglas) {
            sb.append("SI ").append(Expr.aTexto(r.condicion()))
              .append(" ENTONCES GRAVEDAD ").append(r.nivel()).append('\n');
        }
        if (porDefecto != null) {
            sb.append("SINO GRAVEDAD ").append(porDefecto).append('\n');
        }
        return sb.toString();
    }
}
