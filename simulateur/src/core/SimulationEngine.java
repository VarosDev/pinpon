package core;

import generators.EventGenerator;
import http.ApiClient;
import javax.net.ssl.HttpsURLConnection;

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

    static { // Désactive la vérification des certificats SSL
        HttpsURLConnection.setDefaultHostnameVerifier(
                (hostname, session) -> true
        );
    }

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {

        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);
        this.eventGenerator = new EventGenerator(); // ✅ initialisation
        this.scheduler = Executors.newSingleThreadScheduledExecutor(); // ✅ initialisation
    }

    public void start() {
        System.out.println("Démarrage du moteur de simulation...");
        System.out.println("Intervalle de génération: " + INCIDENT_INTERVAL_SECONDS + " secondes");

        System.out.println("Vérification si l'API est prête...");
        int retries = 10;
        while (retries > 0) {
            if (apiClient.healthCheck()) {
                System.out.println("API prête !");
                break;
            } else {
                System.out.println("API pas prête, attente 2s...");
                try {
                    Thread.sleep(2000); // ✅ entouré d'un try/catch
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Thread sleep interrompu");
                }
                retries--;
            }
        }
        if (retries == 0) {
            System.err.println("L'API n'a jamais démarré !");
            System.exit(1);
        }

        if (!apiClient.authenticate()) {
            throw new RuntimeException("Échec authentification Keycloak");
        }

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        // Tâche périodique de génération d'incidents
        scheduler.scheduleAtFixedRate(() -> {
            if (!running)
                return;

            try {
                String incidentJson = eventGenerator.generateIncidentJson();
                String endpoint = eventGenerator.getIncidentEndpoint();

                String response = apiClient.post(endpoint, incidentJson);

                if (response != null) {
                    System.out.println("Total incidents générés: " + eventGenerator.getIncidentCount());
                }

            } catch (Exception e) {
                System.err.println("Erreur lors de la génération d'incident: " + e.getMessage());
            }

        }, 0, INCIDENT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    public void stop() {
        if (running) {
            System.out.println("\nArrêt du moteur de simulation...");
            System.out.println("Nombre total d'incidents générés: " + eventGenerator.getIncidentCount());
            running = false;
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("👋 Simulateur arrêté.");
        }
    }
}
