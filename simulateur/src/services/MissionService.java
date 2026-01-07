package services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import http.ApiClient;
import models.Route;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MissionService {
    private final ApiClient apiClient;
    private final RoutingService routingService;
    private final SerialService serialService;
    private final ObjectMapper mapper;
    private final ScheduledExecutorService scheduler;

    private final int vehicleId; // ID du véhicule simulé
    // Position initiale
    private double currentLat;
    private double currentLon;

    // État
    private boolean isMoving = false;
    private Integer currentInterventionId = null;

    public MissionService(ApiClient apiClient, RoutingService routingService, SerialService serialService,
            int vehicleId, double startLat, double startLon) {
        this.apiClient = apiClient;
        this.routingService = routingService;
        this.serialService = serialService;
        this.vehicleId = vehicleId;
        this.currentLat = startLat;
        this.currentLon = startLon;
        this.mapper = new ObjectMapper();
        this.scheduler = Executors.newScheduledThreadPool(2);
    }

    public void start() {
        boolean demoMode = Boolean.parseBoolean(System.getenv().getOrDefault("DEMO_MODE", "false"));

        if (demoMode) {
            System.out.println("🎭 Mode DEMO activé : Scénario fixe (Caserne -> Part-Dieu).");
            startDemoMission();
        } else {
            System.out.println("🕵️ MissionService démarré. En attente de missions via API...");
            scheduler.scheduleAtFixedRate(this::checkMissions, 0, 5, TimeUnit.SECONDS);
        }
    }

    private void startDemoMission() {
        // Coordonnées fixes pour le test (Ex: Caserne -> Gare Part-Dieu Lyon)
        // Départ (Caserne) : 45.7578, 4.8320 (Vers Bellecour)
        // Arrivée (Part-Dieu) : 45.7601, 4.8600

        // On écrase la position courante pour le test
        this.currentLat = 45.7578;
        this.currentLon = 4.8320;
        double destLat = 45.7601;
        double destLon = 4.8600;

        System.out.println("📍 Destination Fixe : Gare Part-Dieu");

        // On lance la mission directement
        startMission(999, destLat, destLon);
    }

    private void checkMissions() {
        if (isMoving)
            return;
        // ... (Reste du code API existant)
        try {
            // 1. Chercher les interventions pour ce véhicule
            String json = apiClient.sendGet("/api/vehicule-interventions?id_vehicule=" + vehicleId);
            if (json == null)
                return;
            // ... (Jusqu'à la fin de checkMissions)

            JsonNode links = mapper.readTree(json);
            if (links.isArray() && links.size() > 0) {
                // On prend la dernière intervention assignée
                JsonNode lastLink = links.get(links.size() - 1);
                int interventionId = lastLink.get("id_intervention").asInt();

                // Si c'est une nouvelle mission ou celle en cours
                if (currentInterventionId == null || currentInterventionId != interventionId) {
                    processIntervention(interventionId);
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Erreur checkMissions: " + e.getMessage());
        }
    }

    private void processIntervention(int interventionId) {
        try {
            // 2. Vérifier le statut de l'intervention
            String interventionJson = apiClient.sendGet("/api/interventions/" + interventionId);
            JsonNode intervention = mapper.readTree(interventionJson);

            String statut = intervention.get("statut").asText();
            int incidentId = intervention.get("id_incident").asInt();

            if ("En cours".equalsIgnoreCase(statut)) {
                System.out.println("🚨 Nouvelle mission détectée ! Intervention #" + interventionId);

                // 3. Récupérer la destination (Incident)
                String incidentJson = apiClient.sendGet("/api/incidents/" + incidentId);
                JsonNode incident = mapper.readTree(incidentJson);

                double destLat = incident.get("latitude").asDouble();
                double destLon = incident.get("longitude").asDouble();

                System.out.println("📍 Destination : " + incident.get("adresse_sinistre").asText());

                // 4. Calculer l'itinéraire et partir
                startMission(interventionId, destLat, destLon);
            }
        } catch (Exception e) {
            System.err.println("❌ Erreur processIntervention: " + e.getMessage());
        }
    }

    private void startMission(int interventionId, double destLat, double destLon) {
        Route route = routingService.getRoute(currentLat, currentLon, destLat, destLon);

        if (route != null && !route.getCoordinates().isEmpty()) {
            this.currentInterventionId = interventionId;
            this.isMoving = true;

            // Lancer le déplacement dans un thread séparé
            new Thread(() -> moveVehicle(route)).start();
        } else {
            System.err.println("❌ Erreur itinéraire.");
        }
    }

    private void moveVehicle(Route route) {
        System.out.println("🚒 Départ du véhicule !");
        List<double[]> path = route.getCoordinates();

        for (double[] point : path) {
            currentLat = point[0];
            currentLon = point[1];

            // Envoyer position via Série (si disponible)
            String msg = vehicleId + ";" + currentLat + ";" + currentLon;
            serialService.send(msg);

            // Envoyer position via API (Fallback désactivé pour test hardware strict)
            // sendPositionToApi(currentLat, currentLon);

            // Simuler le déplacement (1 point / seconde)
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("🏁 Véhicule arrivé sur les lieux !");
        serialService.send("Véhicule " + vehicleId + " arrivé !");
        isMoving = false;

        // TODO: Notifier le serveur que le véhicule est "Sur les lieux" ?
    }

    private void sendPositionToApi(double lat, double lon) {
        // Format JSON attendu par /api/vehicules/import
        // C'est une LISTE d'objets : [{"id_vehicule": 1, "latitude": ..., "longitude":
        // ...}]
        String json = String.format("[{\"id_vehicule\": %d, \"latitude\": %s, \"longitude\": %s}]",
                vehicleId, Double.toString(lat).replace(',', '.'), Double.toString(lon).replace(',', '.'));

        // On utilise sendPostReturnBody car sendPost est boolean et on s'en fiche un
        // peu du retour précis ici,
        // tant que ça ne plante pas. Mais sendPost(boolean) est plus simple.
        // Attention: sendPost attend un objet unique ou ça dépend?
        // L'endpoint Python attend List[VehiculeUpdatePosition].

        apiClient.sendPost("/api/vehicules/import", json);
    }
}
