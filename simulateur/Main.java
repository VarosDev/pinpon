import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.*;

public class Main {

    private static volatile boolean running = true;

    public static void main(String[] args) {
        System.out.println("🚒 Simulateur démarré...");

        // Configuration URL
        String apiUrl = System.getenv("BACKEND_API_URL");
        if (apiUrl == null || apiUrl.isBlank()) {
            System.out.println("⚠️ Variable BACKEND_API_URL non définie, utilisation de localhost par défaut.");
            apiUrl = "http://localhost:8000";
        }
        System.out.println("🎯 Cible API : " + apiUrl);

        // Créés une seule fois
        final URI targetUri = URI.create(apiUrl);
        final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        // Scheduler au lieu de while(true) + sleep
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        // Gestion arrêt propre (Ctrl+C)
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n🛑 Arrêt du simulateur...");
            running = false;
            scheduler.shutdown();
        }));

        // Tâche de ping
        Runnable pingTask = () -> {
            if (!running)
                return;

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(targetUri)
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                System.out.println(
                        "✅ Ping " + targetUri + " | Code: " + response.statusCode() + " | Body: " + response.body());

            } catch (Exception e) {
                System.err.println("❌ Erreur : " + e.getMessage());
            }
        };

        // Exécute toutes les 3 secondes
        scheduler.scheduleAtFixedRate(pingTask, 0, 3, TimeUnit.SECONDS);
    }
}