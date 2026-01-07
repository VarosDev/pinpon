package core;

import generators.EventGenerator;
import http.ApiClient;
import services.LocationService;

import models.Route;
import services.RoutingService;
import services.SerialService;

import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final LocationService locationService;
    private final SerialService serialService;
    private final ScheduledExecutorService scheduler;
    private final Random random = new Random();
    private volatile boolean running = true;

    // Intervalle de génération d'incidents (en secondes)
    private static final int MIN_INTERVAL_SECONDS = 10; // 1 minute 60
    private static final int MAX_INTERVAL_SECONDS = 250; // 10 minutes 600

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret, String serialPort) {
        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);

        // Initialiser le service de localisation
        this.locationService = new LocationService();

        // Créer le générateur d'événements avec le service de localisation
        this.eventGenerator = new EventGenerator(locationService);

        this.serialService = new SerialService(serialPort);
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
        System.out.println("📍 Intervalle de génération: entre " + MIN_INTERVAL_SECONDS + "s et " + MAX_INTERVAL_SECONDS
                + "s (1-10 min)");

        // 1. Initialiser le port série en premier pour vérifier la com immédiatement
        System.out.println("\n🔌 Connexion au port série...");
        if (serialService.connect()) {
            System.out.println("✅ Port série connecté. Démarrage de la boucle de test GPS.");
            startSerialTestLoop(); // Démarre le thread d'envoi
        } else {
            System.err.println("⚠️ Echec connexion série - mode sans série. (Vérifiez que server.py est arrêté !)");
        }

        // 2. Initialiser le service de localisation (peut prendre du temps)
        System.out.println(
                "\n🗺️ Chargement des coordonnées réalistes depuis OpenStreetMap (cela peut prendre du temps)...");
        locationService.initialize();

        // 3. Vérification de la connectivité avec l'API
        System.out.println("\n🔌 Vérification de la connexion à l'API...");
        if (apiClient.checkHealth()) {
            System.out.println("✅ Connexion à l'API établie !");
        } else {
            System.out.println("⚠️ API non accessible, les requêtes pourraient échouer...");
        }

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

    private void startSerialTestLoop() {
        System.out.println("🚗 Calcul de l'itinéraire de test (Notre-Dame -> Tour Eiffel)...");

        // Coordonnées de test : Notre-Dame vers Tour Eiffel
        double startLat = 48.8530;
        double startLon = 2.3499;
        double endLat = 48.8584;
        double endLon = 2.2945;

        RoutingService routingService = new RoutingService();
        models.Route route = routingService.getRoute(startLat, startLon, endLat, endLon);

        if (route != null && !route.getCoordinates().isEmpty()) {
            final List<double[]> points = route.getCoordinates();
            final int[] currentIndex = { 0 };

            // Envoi toutes les secondes
            scheduler.scheduleAtFixedRate(() -> {
                if (!running)
                    return;

                if (currentIndex[0] < points.size()) {
                    double[] p = points.get(currentIndex[0]);
                    // ID 1 pour le test
                    String msg = "1;" + p[0] + ";" + p[1];
                    serialService.send(msg);
                    currentIndex[0]++;
                } else {
                    System.out.println("🏁 Trajet terminé ! Redémarrage...");
                    currentIndex[0] = 0; // Boucle
                }

            }, 0, 1, TimeUnit.SECONDS);
        } else {
            System.err.println("❌ Impossible de trouver une route pour le test.");
        }
    }

    /**
     * Planifie le prochain incident avec un délai aléatoire.
     */
    private void scheduleNextIncident() {
        if (!running)
            return;

        int delay = getRandomDelay();
        System.out.println(
                "⏱️ Prochain incident dans " + delay + " secondes (" + (delay / 60) + " min " + (delay % 60) + " sec)");

        scheduler.schedule(() -> {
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
