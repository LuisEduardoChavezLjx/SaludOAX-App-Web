package com.saludoax.backend.service;

import java.util.List;

public final class CriteriosTriaje {

    public static final String ESTADO_VALIDACION =
            "PENDIENTE DE VALIDACION POR PERSONAL MEDICO: umbrales propuestos de forma conservadora";

    public static final int EDAD_RIESGO = 65;

    public static final int SISTOLICA_ROJO = 200;
    public static final int DIASTOLICA_ROJO = 130;
    public static final int SISTOLICA_BAJA_ROJO = 80;

    public static final int SISTOLICA_NARANJA = 180;
    public static final int DIASTOLICA_NARANJA = 120;
    public static final int SISTOLICA_BAJA_NARANJA = 90;

    public static final int SISTOLICA_AMARILLO = 140;
    public static final int DIASTOLICA_AMARILLO = 90;

    public static final List<String> PATRONES_MOTIVO_AZUL = List.of(
            "\\bcontrol\\b",
            "\\bresurt",
            "\\breceta",
            "\\btramite"
    );

    public static final int MAXIMO_NIVELES_IA_MENOS_GRAVE = 1;

    private CriteriosTriaje() {}
}
