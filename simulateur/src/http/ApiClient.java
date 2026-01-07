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

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                // Parsing très basique du JSON pour récupérer access_token
                String body = response.body();
                String tokenMarker = "\"access_token\":\"";
                int start = body.indexOf(tokenMarker);
                if (start != -1) {
                    start += tokenMarker.length();
                    int end = body.indexOf("\"", start);
                    this.accessToken = body.substring(start, end);
                    System.out.println("✅ Authentification Keycloak réussie !");
                    return true;
                }
            }

            System.err.println("❌ Échec authentification Keycloak: " + response.statusCode() + " " + response.body());
            return false;

        } catch (Exception e) {
            System.err.println("❌ Erreur connexion Keycloak: " + e.getMessage());
            return false;
        }
    }

    /**
     * Envoie une requête GET à l'API.
     * 
     * @param path Le chemin de l'endpoint (ex: /api/casernes)
     * @return Le corps de la réponse ou null en cas d'erreur
     */
    public String sendGet(String path) {
        return sendGet(path, false);
    }

    private String sendGet(String path, boolean isRetry) {
        try {
            URI targetUri = URI.create(baseUrl + path);
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .GET();

            if (accessToken != null) {
                requestBuilder.header("Authorization", "Bearer " + accessToken);
            }

            HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());

            // Gestion token expiré
            if (response.statusCode() == 401 && !isRetry) {
                System.out.println("🔄 Token expiré ou invalide, tentative de reconnexion...");
                if (login()) {
                    return sendGet(path, true); // Retry avec nouveau token
                }
            }

            // System.out.println("✅ GET " + targetUri + " | Code: " +
            // response.statusCode());
            return response.body();

        } catch (Exception e) {
            System.err.println("❌ Erreur GET " + path + " : " + e.getMessage());
            return null;
        }
    }

    /**
     * Envoie une requête POST avec un body JSON à l'API.
     * 
     * @param path     Le chemin de l'endpoint (ex: /api/incidents)
     * @param jsonBody Le corps de la requête en JSON
     * @return true si la requête a réussi (code 2xx), false sinon
     */
    public boolean sendPost(String path, String jsonBody) {
        return sendPostReturnBody(path, jsonBody) != null;
    }

    public String sendPostReturnBody(String path, String jsonInputString) {
        try {
            URI targetUri = URI.create(baseUrl + path);
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonInputString));

            if (accessToken != null) {
                requestBuilder.header("Authorization", "Bearer " + accessToken);
            }

            HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 401) {
                System.out.println("🔄 Token POST expiré, reconnexion...");
                if (login()) {
                    // Retry once
                    requestBuilder.header("Authorization", "Bearer " + accessToken);
                    response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
                } else {
                    return null;
                }
            }

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                // System.out.println("✅ POST " + path + " Success: " + response.statusCode());
                return response.body();
            } else {
                System.err.println("❌ Erreur POST " + path + " : " + response.statusCode() + " | " + response.body());
                return null;
            }

            this.accessToken = extractAccessToken(response.body());
            return true;

        } catch (Exception e) {
            System.err.println("❌ Exception POST " + path + " : " + e.getMessage());
            return null;
        }
    }

    // =========================
    // API CALLS
    // =========================
    public String get(String path) throws Exception {
        if (accessToken == null && !authenticate()) {
            throw new RuntimeException("Impossible de s'authentifier"); // Première authentification échouée
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 401) {
            if (!authenticate()) {
                throw new RuntimeException("Token expiré et refresh impossible");
            }
            return get(path);
        }

        if (response.statusCode() >= 300) {
            throw new RuntimeException(
                    "API error " + response.statusCode() + ": " + response.body()
            );
        }

        return response.body();
    }
    /**
     * Envoie une requête POST avec un body JSON à l'API protégée par Bearer token.
     * @param path Endpoint, ex: "/api/casernes"
     * @param jsonBody Corps de la requête JSON sous forme de String
     * @return Réponse de l'API en String
     * @throws Exception si la requête échoue
     */
    public String post(String path, String jsonBody) throws Exception {
        boolean errorcode = false;
        URI targetUri = URI.create(baseUrl + path);
        URL url = new URL(targetUri.toString());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");

        if (accessToken != null) {
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        }

        conn.setDoOutput(true);

        System.out.println("Envoi POST à " + targetUri);
        System.out.println("Body: " + jsonBody);

        // Envoi du JSON
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }



        // TOUJOURS lire le code en premier
        int code = conn.getResponseCode();
        System.out.println("Code de réponse : " + code);

        // 🔁 Token expiré
        if (code == 401) {
            System.out.println("Token expiré, tentative de ré-authentification...");
            if (!authenticate()) {
                throw new RuntimeException("Token expiré et refresh impossible");
            }
            return post(path, jsonBody);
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
                    "API POST error " + code + ": " + response
            );
        }

        return response.toString();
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

    private static String extractAccessToken(String json) throws Exception { // Extrait le token d'accès de la réponse JSON
        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(json);
        return node.get("access_token").asText();
    }

    private static SSLContext insecureSslContext() { // Accepte tous les certificats SSL (même invalides) pour ignorer le certificat auto-signé
        try {
            TrustManager[] trustAll = new TrustManager[]{
                new X509TrustManager() {
                    public void checkClientTrusted(X509Certificate[] c, String a) {}
                    public void checkServerTrusted(X509Certificate[] c, String a) {}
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
     * @return true si l'API répond, false sinon
     */
    public boolean healthCheck() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/"))
                    .timeout(Duration.ofSeconds(2)) // timeout court pour healthcheck
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            // Retourne true si code < 300
            return response.statusCode() < 300;

        } catch (Exception e) {
            // Backend pas encore prêt ou erreur réseau
            return false;
        }
    }
}
