package http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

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
}
