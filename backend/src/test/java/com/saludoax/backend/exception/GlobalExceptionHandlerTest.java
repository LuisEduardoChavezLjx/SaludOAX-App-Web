package com.saludoax.backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler manejador = new GlobalExceptionHandler();

    @Test
    void conflictoDevuelve409ConMensaje() {
        ResponseEntity<Map<String, Object>> r = manejador.handleConflicto(new ConflictoException("ocupado"));

        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat(r.getBody()).containsEntry("mensaje", "ocupado").containsEntry("status", 409);
    }

    @Test
    void integridadDevuelve409() {
        ResponseEntity<Map<String, Object>> r = manejador.handleIntegridad(new DataIntegrityViolationException("fk"));

        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat(r.getBody()).containsEntry("mensaje", "La operacion viola una restriccion de integridad");
    }

    @Test
    void argumentoInvalidoDevuelve400() {
        assertThat(manejador.handleIllegalArgument(new IllegalArgumentException("x")).getStatusCode().value())
                .isEqualTo(400);
    }

    @Test
    void cuerpoIlegibleDevuelve400() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("json", mock(HttpInputMessage.class));

        assertThat(manejador.handleSolicitudInvalida(ex).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void cabeceraFaltanteDevuelve400() throws Exception {
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoConParametro", String.class), 0);
        MissingRequestHeaderException ex = new MissingRequestHeaderException("Authorization", parametro);

        assertThat(manejador.handleSolicitudInvalida(ex).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void validacionDevuelve422ConDetalle() throws Exception {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "solicitud");
        resultado.addError(new org.springframework.validation.FieldError("solicitud", "estado", "El estado es obligatorio"));
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoConParametro", String.class), 0);

        ResponseEntity<Map<String, Object>> r =
                manejador.handleValidation(new MethodArgumentNotValidException(parametro, resultado));

        assertThat(r.getStatusCode().value()).isEqualTo(422);
        assertThat(r.getBody().get("detalle")).isEqualTo(Map.of("estado", "El estado es obligatorio"));
    }

    @Test
    void cuentaDesactivadaDevuelve403() {
        ResponseEntity<Map<String, Object>> r = manejador.handleCuentaDesactivada(new DisabledException("x"));

        assertThat(r.getStatusCode().value()).isEqualTo(403);
        assertThat(r.getBody()).containsEntry("mensaje", "Cuenta desactivada");
    }

    @SuppressWarnings("unused")
    private void metodoConParametro(String valor) {
    }
}
