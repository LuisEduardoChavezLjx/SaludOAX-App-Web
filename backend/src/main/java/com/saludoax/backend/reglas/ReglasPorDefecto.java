package com.saludoax.backend.reglas;

/**
 * Reglas iniciales. Equivalen exactamente al calculo determinista que tenia
 * FallbackEstimacionService antes del motor:
 *
 * <ul>
 *   <li>Crisis hipertensiva (sistolica >= 180 o diastolica >= 120): URGENTE.</li>
 *   <li>Presion anormal (sistolica >= 140, diastolica >= 90 o sistolica &lt; 90): MODERADA.</li>
 *   <li>Edad de riesgo (65 o mas) sube un nivel, sin pasar de URGENTE.</li>
 * </ul>
 *
 * La prueba ReglasPorDefectoEquivalenciaTest compara ambos calculos.
 */
public final class ReglasPorDefecto {

    public static final String FUENTE = """
            # Reglas de triage de SaludOAX
            # Se evaluan de arriba hacia abajo y gana la primera que se cumple.

            # Crisis hipertensiva
            SI presion_sistolica >= 180 O presion_diastolica >= 120 ENTONCES GRAVEDAD URGENTE

            # Presion anormal en paciente de 65 años o más
            SI edad >= 65 Y (presion_sistolica >= 140 O presion_diastolica >= 90 O presion_sistolica < 90) ENTONCES GRAVEDAD URGENTE

            # Presion anormal: hipertension o hipotension
            SI presion_sistolica >= 140 O presion_diastolica >= 90 O presion_sistolica < 90 ENTONCES GRAVEDAD MODERADA

            # Edad de riesgo con presion normal
            SI edad >= 65 ENTONCES GRAVEDAD MODERADA

            SINO GRAVEDAD LEVE
            """;

    private ReglasPorDefecto() {}
}
