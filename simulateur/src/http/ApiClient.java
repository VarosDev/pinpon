package http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;

import java.net.HttpURLConnection;
import java.net.URL;

import java.io.OutputStream;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class ApiClient {

    private final String baseUrl;
    private final HttpClient client;

    private final String kcUrl;
    private final String kcRealm;
    private final String kcUser;
    private final String kcPassword;
    private final String kcClientId;
    private final String kcClientSecret;

    private String accessToken;

    public ApiClient(String baseUrl,
            String kcUrl,
            String kcRealm,
            String kcUser,
            String kcPassword,
            String kcClientId,
            String kcClientSecret) {

        this.baseUrl = stripSlash(baseUrl); // Permet de retirer le slash final s'il y en a un
        this.kcUrl = stripSlash(kcUrl); // Permet de retirer le slash final s'il y en a un

        this.kcRealm = kcRealm;
        this.kcUser = kcUser;
        this.kcPassword = kcPassword;
        this.kcClientId = kcClientId;
        this.kcClientSecret = kcClientSecret;

        this.client = HttpClient.newBuilder()
                .sslContext(insecureSslContext()) // DEV ONLY
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    // =========================
    // AUTHENTICATION KEYCLOAK
    // =========================
    public boolean authenticate() {
        try {
            String tokenUrl = kcUrl + "/realms/" + kcRealm
                    + "/protocol/openid-connect/token";

            StringBuilder form = new StringBuilder();
            form.append("grant_type=password");
            form.append("&client_id=").append(encode(kcClientId));
            form.append("&username=").append(encode(kcUser));
            form.append("&password=").append(encode(kcPassword));

            if (kcClientSecret != null && !kcClientSecret.isBlank()) {
                form.append("&client_secret=").append(encode(kcClientSecret));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(tokenUrl))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("Keycloak auth failed:");
                System.err.println(response.body());
                return false;
            }

            this.accessToken = extractAccessToken(response.body());
            return true;

        } catch (Exception e) {
            System.err.println("Erreur connexion Keycloak: " + e.getMessage());
            return false;
        }
    }

    // =========================
    // API CALLS
    // =========================

    public String get(String path) throws Exception {
        return getInternal(path, false);
    }

    private String getInternal(String path, boolean retried) throws Exception {
        if (accessToken == null && !authenticate()) {
            throw new RuntimeException("Impossible de s'authentifier à keycloak"); // Première authentification échouée
        }
        // System.out.println("Access Token: " + accessToken);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // TOUJOURS lire le code en premier
            int code = response.statusCode();
            System.out.println("Code de réponse : " + code);

            // 🔁 Token expiré → retry UNE SEULE FOIS
            if (code == 401) {
                if (retried) {
                    throw new RuntimeException("401 après refresh token");
                }

                System.out.println("Token expiré, tentative de ré-authentification...");
                if (!authenticate()) {
                    throw new RuntimeException("Token expiré et refresh impossible");
                }

                return getInternal(path, true);
            }

        if (code >= 400) {
            throw new RuntimeException(
                "API GET error " + code + ": " + response.body()
            );
        }

        return response.body();
    }

    /**
     * Envoie une requête POST avec un body JSON à l'API protégée par Bearer token.
     * 
     * @param path     Endpoint, ex: "/api/casernes"
     * @param jsonBody Corps de la requête JSON sous forme de String
     * @return Réponse de l'API en String
     * @throws Exception si la requête échoue
     */
    public String post(String path, String jsonBody) throws Exception {
        return postInternal(path, jsonBody, false);
    }

    private String postInternal(String path, String jsonBody, boolean retried) throws Exception {
        if (accessToken == null && !authenticate()) {
            throw new RuntimeException("Impossible de s'authentifier à keycloak");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json") // obligatoire pour certains serveurs
                .version(HttpClient.Version.HTTP_1_1) // force HTTP/1.1
                /*GET → souvent OK avec HTTP/2 par défaut.
                POST avec payload → certains serveurs veulent HTTP/1.1 
                → il faut forcer .version(HttpClient.Version.HTTP_1_1).
                */
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        int code = response.statusCode();
        System.out.println("Code de réponse : " + code);

        // 🔁 Retry 401 une seule fois
        if (code == 401) {
            if (retried) {
                throw new RuntimeException("401 après refresh token");
            }
            System.out.println("Token expiré, tentative de ré-authentification...");
            if (!authenticate()) {
                throw new RuntimeException("Token expiré et refresh impossible");
            }
            return postInternal(path, jsonBody, true);
        }

        if (code >= 400) {
            throw new RuntimeException("API POST error " + code + ": " + response.body());
        }

        return response.body();
    }

    // =========================
    // HELPERS
    // =========================
    private static String encode(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }

    private static String stripSlash(String v) { // Permet de retirer le slash final s'il y en a un
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }

    private static String extractAccessToken(String json) throws Exception { // Extrait le token d'accès de la réponse
                                                                             // JSON
        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(json);
        return node.get("access_token").asText();
    }

    private static SSLContext insecureSslContext() { // Accepte tous les certificats SSL (même invalides) pour ignorer
                                                     // le certificat auto-signé
        try {
            TrustManager[] trustAll = new TrustManager[] {
                    new X509TrustManager() {
                        public void checkClientTrusted(X509Certificate[] c, String a) {
                        }

                        public void checkServerTrusted(X509Certificate[] c, String a) {
                        }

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

    // =========================
    // HEALTHCHECK
    // =========================
    /**
     * Vérifie si le backend est prêt.
     * 
     * @return true si l'API répond, false sinon
     */
    public boolean healthCheck() {
        try {
            get("/");
            return true;
        } catch (Exception e) {
            // Backend pas encore prêt ou erreur réseau
            return false;
        }
    }
}