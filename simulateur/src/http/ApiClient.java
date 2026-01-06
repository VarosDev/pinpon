package http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class ApiClient {
    private final String baseUrl;
    private final HttpClient client;

    public ApiClient(String baseUrl) {
        // Nettoyage de l'URL (slash final)
        if (baseUrl.endsWith("/")) {
            this.baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        } else {
            this.baseUrl = baseUrl;
        }

        // Forcer HTTP/1.1 pour éviter les problèmes d'upgrade avec le serveur
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Envoie une requête GET à l'API.
     * @param path Le chemin de l'endpoint (ex: /api/casernes)
     */
    public void sendGet(String path) {
        try {
            URI targetUri = URI.create(baseUrl + path);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println(
                    "✅ GET " + targetUri + " | Code: " + response.statusCode() + " | Body: " + response.body());

        } catch (Exception e) {
            System.err.println("❌ Erreur GET " + path + " : " + e.getMessage());
        }
    }

    /**
     * Envoie une requête POST avec un body JSON à l'API.
     * @param path Le chemin de l'endpoint (ex: /api/incidents)
     * @param jsonBody Le corps de la requête en JSON
     * @return true si la requête a réussi (code 2xx), false sinon
     */
    public boolean sendPost(String path, String jsonBody) {
        try {
            URI targetUri = URI.create(baseUrl + path);
            
            // Debug: afficher le JSON envoyé
            System.out.println("📤 JSON envoyé: " + jsonBody);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            int statusCode = response.statusCode();

            if (statusCode >= 200 && statusCode < 300) {
                System.out.println("✅ POST " + targetUri + " | Code: " + statusCode + " | Response: " + response.body());
                return true;
            } else {
                System.err.println("⚠️ POST " + targetUri + " | Code: " + statusCode + " | Response: " + response.body());
                return false;
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur POST " + path + " : " + e.getMessage());
            return false;
        }
    }

    /**
     * Vérifie la connectivité avec l'API.
     * @return true si l'API est accessible, false sinon
     */
    public boolean checkHealth() {
        try {
            URI targetUri = URI.create(baseUrl + "/api/casernes");
            System.out.println("🔍 patate de la santé de l'API à " + targetUri);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;

        } catch (Exception e) {
            return false;
        }
    }
}
