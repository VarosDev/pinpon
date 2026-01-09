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
        
        URI targetUri = URI.create(baseUrl + path);
        HttpURLConnection conn = null;

        try {
            URL url = new URL(targetUri.toString());
            conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");

            if (accessToken != null) {
                conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            }

            conn.setDoOutput(true);

            System.out.println("Envoi POST à " + targetUri);

            // Envoi du JSON
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            // TOUJOURS lire le code en premier
            int code = conn.getResponseCode();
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

                return postInternal(path, jsonBody, true);
            }

            // Lecture du body (succès OU erreur)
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

            // Gestion erreurs API
            if (code >= 400) {
                throw new RuntimeException(
                        "API POST error " + code + ": " + response);
            }

            return response.toString();

        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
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
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/"))
                    .timeout(Duration.ofSeconds(2)) // timeout court pour healthcheck
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // Retourne true si code < 300
            return response.statusCode() < 300;

        } catch (Exception e) {
            // Backend pas encore prêt ou erreur réseau
            return false;
        }
    }
}
