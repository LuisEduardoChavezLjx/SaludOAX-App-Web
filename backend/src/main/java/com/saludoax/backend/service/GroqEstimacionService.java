package com.saludoax.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class GroqEstimacionService implements IAEstimacionService {

    private static final Logger log = LoggerFactory.getLogger(GroqEstimacionService.class);

    private static final Duration CONEXION_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration RESPUESTA_TIMEOUT = Duration.ofSeconds(6);

    private static final String PROMPT_SISTEMA =
            "Eres un asistente clinico de triaje para una unidad medica rural de primer nivel (consulta " +
            "ambulatoria). Clasifica la gravedad en cinco niveles y responde unicamente JSON con las claves " +
            "\"gravedad\" y \"tiempoEstimadoMin\". Valores permitidos de \"gravedad\": " +
            "ROJO (nivel 1, atencion inmediata, valorar traslado a urgencias, unos 40 min), " +
            "NARANJA (nivel 2, muy urgente, unos 40 min), " +
            "AMARILLO (nivel 3, urgente, unos 25 min), " +
            "VERDE (nivel 4, poco urgente, unos 15 min), " +
            "AZUL (nivel 5, no urgente: control, resurtido de receta o tramite, unos 10 min). " +
            "\"tiempoEstimadoMin\" es un entero entre 1 y 240 con los minutos de consulta estimados. " +
            "Ante la duda elige el nivel mas grave.";

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private final Clock reloj;

    public GroqEstimacionService(
            @Value("${app.ia.api-url}") String apiUrl,
            @Value("${app.ia.api-key}") String apiKey,
            @Value("${app.ia.model}") String model,
            Clock reloj
    ) {
        this.apiKey = apiKey;
        this.model = model;
        this.reloj = reloj;

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONEXION_TIMEOUT).build());
        requestFactory.setReadTimeout(RESPUESTA_TIMEOUT);

        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public EstimacionResultado estimar(Cita cita) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", construirMensajes(cita)
        );

        String respuesta = restClient.post()
                .header("Authorization", "Bearer " + apiKey)
                .body(body)
                .retrieve()
                .body(String.class);

        return parsearRespuesta(respuesta);
    }

    private List<Map<String, Object>> construirMensajes(Cita cita) {
        return List.of(
                Map.of("role", "system", "content", PROMPT_SISTEMA),
                Map.of("role", "user", "content", construirPromptUsuario(cita))
        );
    }

    private String construirPromptUsuario(Cita cita) {
        Integer edad = cita.getPaciente().getFechaNacimiento() != null
                ? Period.between(cita.getPaciente().getFechaNacimiento(), LocalDate.now(reloj)).getYears()
                : null;
        String notasSalud = cita.getPaciente().getContextoSalud();

        return String.format(
                "Edad: %s. Sexo: %s. Peso: %s kg. Presion arterial: %s/%s. " +
                "Antecedentes y notas de salud del paciente: %s. Motivo de esta consulta: %s.",
                edad != null ? edad : "desconocida",
                cita.getPaciente().getSexo(),
                cita.getPesoKg(),
                cita.getPresionSistolica(),
                cita.getPresionDiastolica(),
                notasSalud != null && !notasSalud.isBlank() ? notasSalud : "sin antecedentes registrados",
                cita.getContextoSalud() != null ? cita.getContextoSalud() : "sin especificar"
        );
    }

    private EstimacionResultado parsearRespuesta(String respuestaCruda) {
        try {
            JsonNode raiz = objectMapper.readTree(respuestaCruda);
            String contenido = raiz.path("choices").get(0).path("message").path("content").asText();
            JsonNode json = objectMapper.readTree(contenido);

            Gravedad gravedad = Gravedad.valueOf(json.path("gravedad").asText().trim().toUpperCase(Locale.ROOT));
            int tiempoEstimadoMin = json.path("tiempoEstimadoMin").asInt();

            return new EstimacionResultado(gravedad, tiempoEstimadoMin, OrigenEstimacion.IA);
        } catch (Exception e) {
            log.error("No se pudo interpretar la respuesta de Groq", e);
            throw new IllegalStateException("Respuesta de IA invalida", e);
        }
    }
}
