package core;

import generators.EventGenerator;
import http.ApiClient;
import javax.net.ssl.HttpsURLConnection;
import services.LocationService;
import services.MissionService;
import services.RoutingService;
import services.SerialService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Random;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final LocationService locationService;
    private final SerialService serialService;
    private final List<MissionService> missionServices;
    private final ScheduledExecutorService scheduler;
    private final Random random = new Random();
    private volatile boolean running = true;

    // Intervalle de génération d'incidents (en secondes)
    private static final int MIN_INTERVAL_SECONDS = 10;   // 1 minute 60
    private static final int MAX_INTERVAL_SECONDS = 15;  // 10 minutes 600 
    

    static { // Désactive la vérification des certificats SSL
        HttpsURLConnection.setDefaultHostnameVerifier(
                (hostname, session) -> true
        );
    }

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {

        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);
        this.locationService = new LocationService();
        this.eventGenerator = new EventGenerator(locationService);
        this.serialService = new SerialService(serialPort);

        // Initialize MissionService
        RoutingService routingService = new RoutingService();
        this.missionServices = new ArrayList<>();

        // Flotte de 4 véhicules (Lyon)
        int[] vehicleIds = { 1, 2, 3, 4 };
        double[][] startPositions = {
                { 45.7601, 4.8600 }, // V1: Part-Dieu
                { 45.7578, 4.8320 }, // V2: Bellecour
                { 45.7675, 4.8335 }, // V3: Hôtel de Ville
                { 45.7410, 4.8190 } // V4: Confluence
        };

        for (int i = 0; i < vehicleIds.length; i++) {
            this.missionServices.add(new MissionService(apiClient, routingService, serialService, vehicleIds[i],
                    startPositions[i][0], startPositions[i][1]));
        }

        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    private int getRandomDelay() {
        return MIN_INTERVAL_SECONDS + random.nextInt(MAX_INTERVAL_SECONDS - MIN_INTERVAL_SECONDS + 1);
    }

    public void start() {
        System.out.println("🚀 Démarrage du moteur de simulation...");

        // 1. Initialiser le port série
        System.out.println("\n🔌 Connexion au port série...");
        if (serialService.connect()) {
            System.out.println("✅ Port série connecté.");
        } else {
            System.err.println("⚠️ Echec connexion série - mode sans série.");
        }

        // 2. Vérification de la connectivité API
        System.out.println("\n🔌 Vérification de la connexion à l'API...");
        if (apiClient.checkHealth()) {
            System.out.println("✅ Connexion à l'API établie !");
        } else {
            System.out.println("⚠️ API non accessible, les requêtes pourraient échouer...");
        }

        // --- MODULE MISSIONS (Déplacement Véhicules) ---
        boolean enableMissions = Boolean.parseBoolean(System.getenv().getOrDefault("ENABLE_MISSIONS", "true"));
        if (enableMissions) {
            System.out
                    .println("\n🕵️ Service de MISSIONS activé (Flotte de " + missionServices.size() + " véhicules).");
            for (MissionService ms : missionServices) {
                ms.start();
            }
        } else {
            System.out.println("\n⏸️ Service de MISSIONS désactivé (ENABLE_MISSIONS=false).");
        }

        // --- MODULE GENERATOR (Incidents) ---
        boolean enableGenerator = Boolean.parseBoolean(System.getenv().getOrDefault("ENABLE_GENERATOR", "true"));
        if (enableGenerator) {
            System.out.println("\n⚡ Générateur d'INCIDENTS activé.");
            System.out.println("🗺️ Chargement des coordonnées réalistes depuis OpenStreetMap...");
            locationService.initialize();

            System.out.println("\n⏱️ Démarrage de la génération d'incidents...");
            scheduleNextIncident();
        } else {
            System.out.println("\n⏸️ Générateur d'INCIDENTS désactivé (ENABLE_GENERATOR=false).");
        }

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
    }

    private void scheduleNextIncident() {
        if (!running)
            return;

        int delay = getRandomDelay();
        System.out.println("⏱️ Prochain incident dans " + delay + " secondes...");

        scheduler.schedule(() -> {
            if (!running)
                return;

            try {
                // 1. Trouver un véhicule DISPONIBLE parmi la flotte
                List<Integer> availableVehicles = new ArrayList<>();
                int[] fleet = { 1, 2, 3, 4 }; // IDs surveillés

                for (int vid : fleet) {
                    try {
                        String vJson = apiClient.sendGet("/api/vehicules/" + vid);
                        ObjectMapper mapper = new ObjectMapper();
                        JsonNode vNode = mapper.readTree(vJson);
                        String statut = vNode.get("statut").asText();

                        if ("DISPONIBLE".equalsIgnoreCase(statut)) {
                            availableVehicles.add(vid);
                        }
                    } catch (Exception e) {
                        System.err.println("⚠️ Impossible de vérifier V" + vid + ": " + e.getMessage());
                    }
                }

                if (availableVehicles.isEmpty()) {
                    System.out.println("⚠️ Aucun véhicule disponible (Tous DISPATCHED/BUSY). Incident annulé.");
                    // On relance quand même pour réessayer plus tard (ou stop si One Shot strict ?)
                    // Pour éviter blocage total, on annule juste cet incident.
                    System.out.println("🛑 Mode 'One Shot' : Fin (Echec disponibilité).");
                    return;
                }

                // 2. Choisir un véhicule au hasard
                int selectedVehicleId = availableVehicles.get(random.nextInt(availableVehicles.size()));
                System.out.println("🚒 Véhicule " + selectedVehicleId + " sélectionné pour l'intervention.");

                // 3. Générer l'incident
                String incidentJson = eventGenerator.generateIncidentJson();
                String endpoint = eventGenerator.getIncidentEndpoint();

                // 4. Envoyer l'incident
                String responseBody = apiClient.sendPostReturnBody(endpoint, incidentJson);

                if (responseBody != null) {
                    System.out.println("✅ Incident créé. Tentative de création d'une intervention...");

                    try {
                        ObjectMapper mapper = new ObjectMapper();
                        JsonNode root = mapper.readTree(responseBody);

                        if (root.has("id_incident")) {
                            int incidentId = root.get("id_incident").asInt();

                            // 5. Créer une intervention pour le Véhicule sélectionné
                            String interventionJson = String.format(
                                    "{\"id_incident\": %d, \"id_caserne\": 1, \"vehicule_ids\": [%d], \"score\": 100.0, \"distance_km\": 5.0}",
                                    incidentId, selectedVehicleId);

                            boolean intervSuccess = apiClient.sendPost("/api/interventions", interventionJson);
                            if (intervSuccess) {
                                System.out.println("✅ Intervention créée pour Véhicule " + selectedVehicleId
                                        + " sur Incident " + incidentId);
                            } else {
                                System.err.println("❌ Echec création intervention.");
                            }
                        }
                    } catch (Exception ex) {
                        System.err.println("❌ Erreur parsing réponse incident: " + ex.getMessage());
                    }
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur génération incident: " + e.getMessage());
            }

            // STOP: On ne relance PAS scheduleNextIncident() pour faire "Un seul aléatoire"
            System.out.println("🛑 Mode 'One Shot' : Fin de la génération d'incidents.");

        }, delay, TimeUnit.SECONDS);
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
            System.out.println("Simulateur arrêté.");
        }
    }
}
