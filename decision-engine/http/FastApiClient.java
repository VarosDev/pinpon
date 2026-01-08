package http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import config.Configuration;
import models.DecisionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.HttpURLConnection;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;

import java.io.OutputStream;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;

import java.util.HashMap;
import java.util.Map;

/**
 * Client HTTP pour communiquer avec l'API FastAPI
 */
public class FastApiClient {

    private static final Logger logger =
            LoggerFactory.getLogger(FastApiClient.class);

    private static final ObjectMapper mapper = new ObjectMapper();

    private static String accessToken = null;

    private static final HttpClient client = HttpClient.newBuilder()
            .sslContext(insecureSslContext()) // ⚠️ DEV ONLY
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // =========================
    // AUTHENTICATION KEYCLOAK
    // =========================
    public static boolean authenticate() {
        try {
            String tokenUrl = Configuration.KCURL + "/realms/"
                    + Configuration.KCREALM
                    + "/protocol/openid-connect/token";

            StringBuilder form = new StringBuilder();
            form.append("grant_type=password");
            form.append("&client_id=").append(encode(Configuration.KC_CLIENT_ID));
            form.append("&username=").append(encode(Configuration.KCUSER));
            form.append("&password=").append(encode(Configuration.KC_PASSWORD));

            if (Configuration.KC_CLIENT_SECRET != null
                    && !Configuration.KC_CLIENT_SECRET.isBlank()) {
                form.append("&client_secret=")
                        .append(encode(Configuration.KC_CLIENT_SECRET));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(tokenUrl))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                logger.error("Keycloak auth failed: {}", response.body());
                return false;
            }

            accessToken = extractAccessToken(response.body());
            logger.info("Keycloak authentication successful");
            return true;

        } catch (Exception e) {
            logger.error("Erreur connexion Keycloak", e);
            return false;
        }
    }

    // =========================
    // CREATE INTERVENTION (POST)
    // =========================
    public static void createIntervention(DecisionResult decision)
            throws Exception {

        if (accessToken == null && !authenticate()) {
            throw new RuntimeException("Échec authentification Keycloak");
        }

        String endpoint =
                Configuration.FASTAPI_BASE_URL + "/api/interventions";

        Map<String, Object> payload = new HashMap<>();
        payload.put("id_incident", decision.idIncident());
        payload.put("id_caserne", decision.idCaserneChoisie());
        payload.put("vehicule_ids", decision.idsVehiculesAssignes());
        payload.put("score", decision.score());
        payload.put("distance_km", decision.distance());

        // Ajouter les détails multi-casernes si applicable
        if (decision.isMultiCaserne()) {
            payload.put("multi_caserne", true);
            payload.put("casernes_impliquees", decision.vehiculesByCaserne());
            logger.info("Creating multi-caserne intervention: {} casernes involved",
                decision.getCaserneCount());
        }

        String jsonPayload = mapper.writeValueAsString(payload);
        logger.info("POST {}", endpoint);
        logger.debug("Body: {}", jsonPayload);

        URI uri = URI.create(endpoint);
        HttpURLConnection conn =
                (HttpURLConnection) new URL(uri.toString()).openConnection();

        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        conn.setDoOutput(true);

        // Envoi JSON
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonPayload.getBytes(StandardCharsets.UTF_8));
        }

        // ⚠️ TOUJOURS lire le code avant le body
        int code = conn.getResponseCode();
        logger.info("FastAPI response code: {}", code);

        // 🔁 Token expiré
        if (code == 401) {
            logger.warn("Token expiré, re-authentification...");
            if (!authenticate()) {
                throw new RuntimeException("Token expiré et refresh impossible");
            }
            createIntervention(decision);
            return;
        }

        // Lire body succès ou erreur
        InputStream is = (code >= 400)
                ? conn.getErrorStream()
                : conn.getInputStream();

        StringBuilder response = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
            }
        }

        if (code >= 400) {
            throw new RuntimeException(
                    "FastAPI error " + code + ": " + response
            );
        }

        logger.info("Intervention created successfully");
    }

    // =========================
    // HELPERS
    // =========================
    private static String encode(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }

    private static String extractAccessToken(String json) throws Exception {
        JsonNode node = mapper.readTree(json);
        return node.get("access_token").asText();
    }

    private static SSLContext insecureSslContext() {
        try {
            TrustManager[] trustAll = new TrustManager[]{
                new X509TrustManager() {
                    public void checkClientTrusted(
                            X509Certificate[] c, String a) {}
                    public void checkServerTrusted(
                            X509Certificate[] c, String a) {}
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
            };

            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, trustAll, new SecureRandom());
            return ctx;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
