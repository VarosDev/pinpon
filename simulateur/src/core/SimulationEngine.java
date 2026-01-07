package core;

import generators.EventGenerator;
import http.ApiClient;
import services.LocationService;

import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final LocationService locationService;
    private final ScheduledExecutorService scheduler;
    private final Random random = new Random();
    private volatile boolean running = true;

    // Intervalle de génération d'incidents (en secondes)
    private static final int MIN_INTERVAL_SECONDS = 60;   // 1 minute 60
    private static final int MAX_INTERVAL_SECONDS = 600;  // 10 minutes 600 

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {
        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);

        // Initialiser le service de localisation
        this.locationService = new LocationService();

        // Créer le générateur d'événements avec le service de localisation
        this.eventGenerator = new EventGenerator(locationService);
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    /**
     * Génère un délai aléatoire entre MIN et MAX secondes.
     */
    private int getRandomDelay() {
        return MIN_INTERVAL_SECONDS + random.nextInt(MAX_INTERVAL_SECONDS - MIN_INTERVAL_SECONDS + 1);
    }

    public void start() {
        System.out.println("🚀 Démarrage du moteur de simulation...");
        System.out.println("📍 Intervalle de génération: entre " + MIN_INTERVAL_SECONDS + "s et " + MAX_INTERVAL_SECONDS + "s (1-10 min)");

        // Initialiser le service de localisation (chargement des coordonnées depuis OpenStreetMap)
        System.out.println("\n🗺️ Chargement des coordonnées réalistes depuis OpenStreetMap...");
        locationService.initialize();

        // Vérification de la connectivité avec l'API
        System.out.println("\n🔌 Vérification de la connexion à l'API...");
        if (apiClient.checkHealth()) {
            System.out.println("✅ Connexion à l'API établie !");
        } else {
            System.out.println("⚠️ API non accessible, les requêtes pourraient échouer...");
        }

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        // Planifier le premier incident
        System.out.println("\n⏱️ Démarrage de la génération d'incidents...");
        scheduleNextIncident();
    }

    /**
     * Planifie le prochain incident avec un délai aléatoire.
     */
    private void scheduleNextIncident() {
        if (!running) return;

        int delay = getRandomDelay();
        System.out.println("⏱️ Prochain incident dans " + delay + " secondes (" + (delay / 60) + " min " + (delay % 60) + " sec)");

        scheduler.schedule(() -> {
            if (!running) return;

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

            // Planifier le prochain incident
            scheduleNextIncident();

        }, delay, TimeUnit.SECONDS);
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
