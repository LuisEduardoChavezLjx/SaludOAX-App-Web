package com.saludoax.backend.exception;

import com.saludoax.backend.reglas.ErrorCompilacion;

import java.util.List;

/**
 * Se lanza al intentar guardar reglas que no compilan.
 */
public class ReglasInvalidasException extends RuntimeException {

    private final List<ErrorCompilacion> errores;

    public ReglasInvalidasException(List<ErrorCompilacion> errores) {
        super("Las reglas tienen errores y no se guardaron");
        this.errores = List.copyOf(errores);
    }

    public List<ErrorCompilacion> getErrores() {
        return errores;
    }
}
