import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("🚒 Simulateur démarré...");

        String apiUrl = System.getenv("BACKEND_API_URL");
        if (apiUrl != null) {
            apiUrl = apiUrl.trim();
        }
        if (apiUrl == null || apiUrl.isEmpty()) {
            System.out.println("⚠️ Variable BACKEND_API_URL non définie, utilisation de localhost par défaut.");
            apiUrl = "http://localhost:8000";
        }
        System.out.println("🎯 Cible API : '" + apiUrl + "'");

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        while (true) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(apiUrl))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                System.out.println("✅ Ping " + apiUrl + " | Code: " + response.statusCode());
            } catch (Exception e) {
                System.err.println("❌ Erreur de connexion au backend (" + apiUrl + ") : " + e.getMessage());
            }

            Thread.sleep(3000); // pause 3s
        }
    }
}
