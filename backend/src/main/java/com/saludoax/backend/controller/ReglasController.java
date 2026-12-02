package com.saludoax.backend.controller;

import com.saludoax.backend.dto.ReglasDTOs.FuenteRequest;
import com.saludoax.backend.dto.ReglasDTOs.ProbarRequest;
import com.saludoax.backend.dto.ReglasDTOs.PruebaDTO;
import com.saludoax.backend.dto.ReglasDTOs.ReglasActivasDTO;
import com.saludoax.backend.reglas.CompiladorReglas;
import com.saludoax.backend.service.MotorReglasService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Administracion de las reglas de triage del calculo sin IA.
 */
@RestController
@RequestMapping("/api/admin/reglas")
@PreAuthorize("hasRole('ADMIN')")
public class ReglasController {

    private final MotorReglasService motorReglasService;

    public ReglasController(MotorReglasService motorReglasService) {
        this.motorReglasService = motorReglasService;
    }

    /** Reglas activas (o las de por defecto si nunca se han guardado). */
    @GetMapping
    public ResponseEntity<ReglasActivasDTO> obtenerActivas() {
        return ResponseEntity.ok(motorReglasService.obtenerActivas());
    }

    /** Ejecuta todas las fases del compilador sin guardar. Siempre responde 200 con el detalle de cada fase. */
    @PostMapping("/compilar")
    public ResponseEntity<CompiladorReglas.Resultado> compilar(@Valid @RequestBody FuenteRequest request) {
        return ResponseEntity.ok(motorReglasService.compilar(request.fuente()));
    }

    /** Compila y ejecuta las reglas con los signos vitales de un paciente de ejemplo. */
    @PostMapping("/probar")
    public ResponseEntity<PruebaDTO> probar(@Valid @RequestBody ProbarRequest request) {
        return ResponseEntity.ok(motorReglasService.probar(request));
    }

    /** Guarda y activa las reglas. Responde 422 si no compilan. */
    @PutMapping
    public ResponseEntity<ReglasActivasDTO> guardar(@Valid @RequestBody FuenteRequest request, Authentication auth) {
        return ResponseEntity.ok(motorReglasService.guardar(request.fuente(), auth.getName()));
    }

    /** Vuelve a activar las reglas por defecto (equivalentes al calculo original). */
    @PostMapping("/restaurar")
    public ResponseEntity<ReglasActivasDTO> restaurar(Authentication auth) {
        return ResponseEntity.ok(motorReglasService.restaurarPorDefecto(auth.getName()));
    }
}
