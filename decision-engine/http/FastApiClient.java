package http;

import com.fasterxml.jackson.databind.ObjectMapper;
import config.Configuration;
import models.DecisionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Client HTTP pour communiquer avec l'API FastAPI
 */
public class FastApiClient {
    private static final Logger logger = LoggerFactory.getLogger(FastApiClient.class);

    private static final HttpClient client = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * Crée une intervention via l'API FastAPI
     * @param decision Résultat de la décision (caserne + véhicules)
     * @throws Exception En cas d'erreur HTTP ou de sérialisation
     */
    public static void createIntervention(DecisionResult decision) throws Exception {
        String endpoint = Configuration.FASTAPI_BASE_URL + "/api/interventions";

        // Construire le payload JSON
        Map<String, Object> payload = new HashMap<>();
        payload.put("id_incident", decision.idIncident());
        payload.put("id_caserne", decision.idCaserneChoisie());
        payload.put("vehicule_ids", decision.idsVehiculesAssignes());
        payload.put("score", decision.score());
        payload.put("distance_km", decision.distance());

        String jsonPayload = mapper.writeValueAsString(payload);
        logger.info("Sending intervention to FastAPI: {}", jsonPayload);

        // Construire la requête HTTP POST
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(endpoint))
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(15))
            .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
            .build();

        // Envoyer la requête
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // Vérifier le statut de la réponse
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            logger.info("Intervention created successfully. Status: {}, Response: {}",
                response.statusCode(), response.body());
        } else {
            logger.error("FastAPI error: status={}, body={}", response.statusCode(), response.body());
            throw new RuntimeException(
                "FastAPI returned status " + response.statusCode() + ": " + response.body()
            );
        }
    }
}
