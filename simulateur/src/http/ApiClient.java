package http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;
import java.security.SecureRandom;
import java.util.Properties;

public class ApiClient {
    private final String baseUrl;
    private final HttpClient client;

    // Keycloak config
    private final String kcUrl;
    private final String kcRealm;
    private final String kcUser;
    private final String kcPassword;
    private final String kcClientId;
    private final String kcClientSecret;

    private String accessToken;

    public ApiClient(String baseUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {
        // Nettoyage de l'URL (slash final)
        if (baseUrl.endsWith("/")) {
            this.baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        } else {
            this.baseUrl = baseUrl;
        }

        this.kcUrl = kcUrl.endsWith("/") ? kcUrl.substring(0, kcUrl.length() - 1) : kcUrl;
        this.kcRealm = kcRealm;
        this.kcUser = kcUser;
        this.kcPassword = kcPassword;
        this.kcClientId = kcClientId;
        this.kcClientSecret = kcClientSecret;

        // Configurer un TrustManager qui accepte tout (pour contourner l'erreur SSL
        // auto-signé)
        TrustManager[] trustAllCerts = new TrustManager[] {
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() {
                        return null;
                    }

                    public void checkClientTrusted(X509Certificate[] certs, String authType) {
                    }

                    public void checkServerTrusted(X509Certificate[] certs, String authType) {
                    }
                }
        };

        SSLContext sslContext;
        try {
            sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            // Pour ne pas planter sur les hostnames qui ne matchent pas
            System.setProperty("jdk.internal.httpclient.disableHostnameVerification", "true");

        } catch (Exception e) {
            throw new RuntimeException("Impossible de configurer SSL", e);
        }

        // Forcer HTTP/1.1 pour éviter les problèmes d'upgrade avec le serveur
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .sslContext(sslContext) // Utiliser le contexte SSL permissif
                .build();

        // Tentative de connexion initiale
        login();
    }

    /**
     * Authentification auprès de Keycloak pour récupérer un token.
     */
    private boolean login() {
        try {
            System.out.println("🔐 Connexion à Keycloak...");
            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token", kcUrl, kcRealm);

            String formData;

            // Si un secret est fourni, on utilise client_credentials (Service Account)
            // Sinon on fallback sur password (User)
            if (kcClientSecret != null && !kcClientSecret.isBlank()) {
                System.out.println("ℹ️ Utilisation du mode Service Account (client_credentials)");
                formData = String.format("grant_type=client_credentials&client_id=%s&client_secret=%s",
                        kcClientId, kcClientSecret);
            } else {
                System.out.println("ℹ️ Utilisation du mode Utilisateur (password)");
                formData = String.format("grant_type=password&client_id=%s&username=%s&password=%s",
                        kcClientId, kcUser, kcPassword);
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(tokenUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(formData))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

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
     */
    public void sendGet(String path) {
        sendGet(path, false);
    }

    private void sendGet(String path, boolean isRetry) {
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
                    sendGet(path, true); // Retry avec nouveau token
                    return;
                }
            }

            System.out.println(
                    "✅ GET " + targetUri + " | Code: " + response.statusCode() + " | Body: " + response.body());

        } catch (Exception e) {
            System.err.println("❌ Erreur GET " + path + " : " + e.getMessage());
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
        return sendPost(path, jsonBody, false);
    }

    private boolean sendPost(String path, String jsonBody, boolean isRetry) {
        try {
            URI targetUri = URI.create(baseUrl + path);

            // Debug: afficher le JSON envoyé
            System.out.println("📤 JSON envoyé: " + jsonBody);

            var requestBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));

            if (accessToken != null) {
                requestBuilder.header("Authorization", "Bearer " + accessToken);
            }

            HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());

            int statusCode = response.statusCode();

            // Gestion token expiré
            if (statusCode == 401 && !isRetry) {
                System.out.println("🔄 Token expiré ou invalide, tentative de reconnexion...");
                if (login()) {
                    return sendPost(path, jsonBody, true); // Retry
                }
            }

            if (statusCode >= 200 && statusCode < 300) {
                System.out
                        .println("✅ POST " + targetUri + " | Code: " + statusCode + " | Response: " + response.body());
                return true;
            } else {
                System.err
                        .println("⚠️ POST " + targetUri + " | Code: " + statusCode + " | Response: " + response.body());
                return false;
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur POST " + path + " : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Vérifie la connectivité avec l'API.
     * 
     * @return true si l'API est accessible, false sinon
     */
    public boolean checkHealth() {
        try {
            // On vérifie d'abord si on a un token
            if (accessToken == null) {
                boolean logged = login();
                if (!logged)
                    return false;
            }

            URI targetUri = URI.create(baseUrl + "/api/casernes"); // Nécessite auth maintenant
            var requestBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(5))
                    .GET();

            if (accessToken != null) {
                requestBuilder.header("Authorization", "Bearer " + accessToken);
            }

            HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;

        } catch (Exception e) {
            return false;
        }
    }
}
