package modules;

import services.LocationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class IncidentSimulator {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final LocationService locationService = new LocationService();
    private final Random random = new Random();
    private final int intervalMs;
    
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    
    // Keycloak & API Config
    private final String KEYCLOAK_URL;
    private final String KEYCLOAK_REALM;
    private final String KEYCLOAK_CLIENT_ID;
    private final String KEYCLOAK_USER;
    private final String KEYCLOAK_PASSWORD;
    private final String API_URL;

    private String accessToken = null;

    public IncidentSimulator(int intervalMs) {
        this.intervalMs = intervalMs;
        System.out.println("🔧 Configuration IncidentSimulator...");
        
        this.locationService.initialize();
        
        this.httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        this.mapper = new ObjectMapper();

        // Load Env Vars
        this.KEYCLOAK_URL = System.getenv("KEYCLOAK_URL");
        this.KEYCLOAK_REALM = System.getenv("KEYCLOAK_REALM");
        this.KEYCLOAK_CLIENT_ID = System.getenv("KEYCLOAK_CLIENT_ID");
        this.KEYCLOAK_USER = System.getenv("KEYCLOAK_USER_JAVA");
        this.KEYCLOAK_PASSWORD = System.getenv("KEYCLOAK_PASSWORD_JAVA");
        
        // Construct API URL
        String baseUrl = System.getenv("API_URL"); // http://localhost:8000
        if (baseUrl == null || baseUrl.isEmpty()) {
            baseUrl = "http://localhost:8000";
        }
        // Ensure no trailing slash
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        this.API_URL = baseUrl + "/api/incidents";
        
        System.out.println("  Auth Config: " + KEYCLOAK_URL + " / " + KEYCLOAK_REALM + " / " + KEYCLOAK_USER);
        System.out.println("  API URL: " + API_URL);
    }

    private int incidentCount = 0;
    private static final int MAX_INCIDENTS = 5;

    public void start() {
        System.out.println("[INCIDENT] Démarrage du simulateur d'incidents (Max: " + MAX_INCIDENTS + ")...");
        scheduler.scheduleAtFixedRate(this::generateIncident, 0, intervalMs, TimeUnit.MILLISECONDS);
    }

    private void generateIncident() {
        if (incidentCount >= MAX_INCIDENTS) {
            // System.out.println("🛑 Max incidents atteints. Pause.");
            return;
        }

        try {
            // 1. Authentification (si besoin)
            if (accessToken == null) {
                System.out.println("🔐 Authentification Keycloak en cours...");
                accessToken = getKeycloakToken();
                if (accessToken == null) {
                    System.err.println("❌ Impossible d'obtenir le token. Abandon.");
                    return;
                }
            }

            // 2. Données Incident
            int typeId = 1 + random.nextInt(7);
            LocationService.Location loc = locationService.getRandomLocation(typeId);

            // 3. Construction Payload JSON
            ObjectNode json = mapper.createObjectNode();
            json.put("description", "Incident simulé (Java) - Type " + typeId);
            json.put("id_type_incident", typeId);
            json.put("adresse_sinistre", loc.address);
            json.put("latitude", loc.latitude);
            json.put("longitude", loc.longitude);
            json.put("statut", "En attente"); // Optionnel mais explicite

            // 4. Envoi API
            boolean success = sendToApi(json);
            
            // Si 401, on réessaie une fois avec un nouveau token
            if (!success && accessToken == null) {
                 System.out.println("🔄 Retry avec nouveau token...");
                 accessToken = getKeycloakToken();
                 success = sendToApi(json);
            }

            if (success) {
                 incidentCount++;
                 System.out.println("[INCIDENT] ("+incidentCount+"/"+MAX_INCIDENTS+") Créé avec succès : " + loc.address);
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur IncidentSimulator: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Copie adaptée de la logique Python/Postman pour obtenir le token
    private String getKeycloakToken() {
        try {
            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token", KEYCLOAK_URL, KEYCLOAK_REALM);
            
            Map<String, String> formData = new HashMap<>();
            formData.put("grant_type", "password");
            formData.put("client_id", KEYCLOAK_CLIENT_ID);
            formData.put("username", KEYCLOAK_USER);
            formData.put("password", KEYCLOAK_PASSWORD);
            // Pas de client_secret si public client, mais le code python en a un. Ajoutons-le si présent.
            String secret = System.getenv("KEYCLOAK_CLIENT_SECRET");
            if (secret != null && !secret.isEmpty()) {
                formData.put("client_secret", secret);
            }

            String formEncoded = formData.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(tokenUrl))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formEncoded))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode root = mapper.readTree(response.body());
                return root.get("access_token").asText();
            } else {
                System.err.println("❌ Erreur Keycloak (" + response.statusCode() + "): " + response.body());
                return null;
            }
        } catch (Exception e) {
            System.err.println("❌ Exception Keycloak: " + e.getMessage());
            return null;
        }
    }

    private boolean sendToApi(ObjectNode payload) {
        try {
            String jsonStr = mapper.writeValueAsString(payload);
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + accessToken)
                .POST(HttpRequest.BodyPublishers.ofString(jsonStr))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 201 || response.statusCode() == 200) {
                return true;
            } else if (response.statusCode() == 401) {
                System.out.println("⚠️ Token expiré ou invalide (401).");
                accessToken = null; // Force refresh au prochain appel
                return false;
            } else {
                System.err.println("⚠️ Erreur API Incident (" + response.statusCode() + "): " + response.body());
                return false;
            }
        } catch (Exception e) {
            System.err.println("❌ Exception API: " + e.getMessage());
            return false;
        }
    }
}
