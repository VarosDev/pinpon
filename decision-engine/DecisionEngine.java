import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class DecisionEngine {

    private static final int POLL_INTERVAL_MS = 10_000; // 10 secondes

    public static void main(String[] args) throws InterruptedException {
        String backendUrl = System.getenv("BACKEND_URL");
        if (backendUrl == null || backendUrl.isBlank()) {
            // Valeur par défaut si non fourni
            backendUrl = "http://backend:3000";
        }

        System.out.println("🧠 Decision Engine démarré");
        System.out.println("➡️ Backend URL : " + backendUrl);

        HttpClient client = HttpClient.newHttpClient();

        while (true) {
            try {
                pollBackendForDecisions(client, backendUrl);
            } catch (Exception e) {
                System.err.println("❌ Erreur lors de l’appel au backend : " + e.getMessage());
            }

            Thread.sleep(POLL_INTERVAL_MS);
        }
    }

    private static void pollBackendForDecisions(HttpClient client, String backendUrl) throws IOException, InterruptedException {
        // À adapter à ton API : /decisions/pending est un exemple
        String url = backendUrl + "/decisions/pending";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        System.out.println("🔍 Check des décisions en attente...");

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        int status = response.statusCode();
        String body = response.body();

        System.out.println("📥 Réponse backend (" + status + ") : " + body);

        if (status == 200 && body != null && !body.isBlank()) {
            // 👉 Ici tu mettras ta logique :
            // - parser le JSON (liste de décisions)
            // - pour chaque décision, calculer la meilleure caserne
            // - faire un POST /decisions/{id}/apply ou équivalent

            // Pour l’instant, on se contente de log
            System.out.println("🧮 TODO: calculer la meilleure caserne pour : " + body);
        } else if (status == 204) {
            System.out.println("✅ Aucune décision en attente.");
        } else {
            System.out.println("⚠️ Statut inattendu : " + status);
        }
    }
}
