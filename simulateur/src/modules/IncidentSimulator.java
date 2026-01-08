package modules;

import services.LocationService;
import generators.EventGenerator;
import http.ApiClient;

import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IncidentSimulator {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final LocationService locationService = new LocationService();
    private final EventGenerator eventGenerator;
    private final Random random = new Random();

    // keycloak & client
    private final ApiClient apiClient;

    private static final int MAX_INCIDENTS = 5;
    private final int intervalMs;

    public IncidentSimulator(int intervalMs) {
        this.intervalMs = intervalMs;
        System.out.println("🔧 Configuration IncidentSimulator...");

        // Initialisation du service de localisation (async)
        new Thread(() -> {
             this.locationService.initialize();
        }).start();
        
        // Initialisation du générateur
        this.eventGenerator = new EventGenerator(this.locationService);

        // Récupération des ENV
        String kcUrl = System.getenv("KEYCLOAK_URL");
        String kcRealm = System.getenv("KEYCLOAK_REALM");
        String kcClientId = System.getenv("KEYCLOAK_CLIENT_ID");
        String kcUser = System.getenv("KEYCLOAK_USER_JAVA");
        String kcPass = System.getenv("KEYCLOAK_PASSWORD_JAVA");
        String kcSecret = System.getenv("KEYCLOAK_CLIENT_SECRET");
        
        String apiUrl = System.getenv("API_URL");
        if (apiUrl == null || apiUrl.isEmpty()) apiUrl = "http://localhost:8000";

        System.out.println("  Auth Config: " + kcUrl + " / " + kcRealm + " / " + kcUser);
        System.out.println("  API URL: " + apiUrl);

        // Création du client API
        this.apiClient = new ApiClient(
            apiUrl,
            kcUrl,
            kcRealm,
            kcUser,
            kcPass,
            kcClientId,
            kcSecret
        );
    }

    public void start() {
        System.out.println("[INCIDENT] Démarrage du simulateur d'incidents (Max: " + MAX_INCIDENTS + ")...");
        // Premier tir immédiat
        scheduler.schedule(this::generateIncident, 1000, TimeUnit.MILLISECONDS);
    }

    private void generateIncident() {
        if (eventGenerator.getIncidentCount() >= MAX_INCIDENTS) {
            System.out.println("✅ Max incidents atteints. Fin de la simulation d'incidents.");
            return;
        }

        try {
            // 1. Génération JSON
            String jsonPayload = eventGenerator.generateIncidentJson();

            // 2. Envoi API (ApiClient gère l'auth et le retry)
            String endpoint = eventGenerator.getIncidentEndpoint(); 
            String response = apiClient.post(endpoint, jsonPayload);

            System.out.println("   -> Envoyé avec succès. Réponse: " + response);

        } catch (Exception e) {
            System.err.println("❌ Erreur IncidentSimulator: " + e.getMessage());
        } finally {
            scheduleNext();
        }
    }

    private void scheduleNext() {
        if (eventGenerator.getIncidentCount() < MAX_INCIDENTS) {
            // Délai aléatoire entre 0 et 60s
            int delay = random.nextInt(60001); 
            System.out.println("⏳ Prochain incident dans " + (delay / 1000) + "s ...");
            scheduler.schedule(this::generateIncident, delay, TimeUnit.MILLISECONDS);
        }
    }
}
