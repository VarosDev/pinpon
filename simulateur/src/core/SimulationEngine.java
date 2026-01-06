package core;

import generators.EventGenerator;
import http.ApiClient;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final ScheduledExecutorService scheduler;
    private volatile boolean running = true;

    // Intervalle de génération d'incidents (en secondes)
    private static final int INCIDENT_INTERVAL_SECONDS = 10;

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {
        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);
        this.eventGenerator = new EventGenerator();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void start() {
        System.out.println("🚀 Démarrage du moteur de simulation...");
        System.out.println("📍 Intervalle de génération: " + INCIDENT_INTERVAL_SECONDS + " secondes");

        // Vérification de la connectivité avec l'API
        System.out.println("🔌 Vérification de la connexion à l'API...");
        if (apiClient.checkHealth()) {
            System.out.println("✅ Connexion à l'API établie !");
        } else {
            System.out.println("⚠️ API non accessible, les requêtes pourraient échouer...");
        }

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        // Tâche périodique de génération d'incidents
        scheduler.scheduleAtFixedRate(() -> {
            if (!running)
                return;

            try {
                // Générer un incident et l'envoyer à l'API
                String incidentJson = eventGenerator.generateIncidentJson();
                String endpoint = eventGenerator.getIncidentEndpoint();

                boolean success = apiClient.sendPost(endpoint, incidentJson);

                if (success) {
                    System.out.println("📊 Total incidents générés: " + eventGenerator.getIncidentCount());
                }

            } catch (Exception e) {
                System.err.println("❌ Erreur lors de la génération d'incident: " + e.getMessage());
            }

        }, 0, INCIDENT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    public void stop() {
        if (running) {
            System.out.println("\n🛑 Arrêt du moteur de simulation...");
            System.out.println("📊 Nombre total d'incidents générés: " + eventGenerator.getIncidentCount());
            running = false;
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
            System.out.println("👋 Simulateur arrêté.");
        }
    }
}
