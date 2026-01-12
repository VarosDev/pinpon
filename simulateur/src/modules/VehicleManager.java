package modules;

import core.DatabaseManager;
import services.SerialService;
import services.RoutingService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.List;

public class VehicleManager {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Map<Integer, VehicleState> vehicles = new HashMap<>();
    private static final double SPEED = 0.002 / 15; // Ajusté pour 200ms (était 0.002 pour 3000ms)
    private final SerialService serialService;
    private final RoutingService routingService;

    public VehicleManager() {
        // Init SerialService
        String serialPort = System.getenv().getOrDefault("SERIAL_PORT", "COM3");
        this.serialService = new SerialService(serialPort);
        this.routingService = new RoutingService();
    }

    public void start() {
        System.out.println("[VEHICLE] Démarrage du gestionnaire de véhicules...");

        // Connexion Série
        if (serialService.connect()) {
            System.out.println("✅ Série connecté (" + System.getenv().getOrDefault("SERIAL_PORT", "COM3") + ")");
        } else {
            System.out.println("⚠️ Série non connecté (Mode simulation sans matériel)");
        }

        // Rafraichissement toutes les 200ms pour fluidité (5 FPS)
        scheduler.scheduleAtFixedRate(this::tick, 0, 200, TimeUnit.MILLISECONDS);
    }

    private void tick() {
        try {
            Connection conn = DatabaseManager.getInstance().getConnection();
            String query = """
                        SELECT vi.id_vehicule, i.id_intervention, inc.latitude as target_lat, inc.longitude as target_lon, i.statut as intervention_statut
                        FROM Vehicule_Intervention vi
                        JOIN Intervention i ON vi.id_intervention = i.id_intervention
                        JOIN Incident inc ON i.id_incident = inc.id_incident
                        WHERE i.statut != 'TERMINE'
                    """;

            try (PreparedStatement stmt = conn.prepareStatement(query);
                    ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    int id = rs.getInt("id_vehicule");
                    int idIntervention = rs.getInt("id_intervention");
                    double targetLat = rs.getDouble("target_lat");
                    double targetLon = rs.getDouble("target_lon");
                    String interventionStatut = rs.getString("intervention_statut");

                    updateVehicle(conn, id, idIntervention, targetLat, targetLon, interventionStatut);
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Erreur SQL VehicleManager: " + e.getMessage());
        }
    }

    private void updateVehicle(Connection conn, int id, int idIntervention, double incidentLat, double incidentLon, String interventionStatut) {
        VehicleState state = vehicles.get(id);

        if (state == null) {
            double startLat = 45.75;
            double startLon = 4.85;
            double caserneLat = 45.75;
            double caserneLon = 4.85;

            String query = "SELECT c.latitude, c.longitude FROM Vehicule v JOIN Caserne c ON v.id_caserne = c.id_caserne WHERE v.id_vehicule = ?";
            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setInt(1, id);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        caserneLat = rs.getDouble("latitude");
                        caserneLon = rs.getDouble("longitude");
                        startLat = caserneLat;
                        startLon = caserneLon;
                        System.out.println("[VEHICLE] ID:" + id + " - Init caserne: " + caserneLat + "," + caserneLon);
                    }
                }
            } catch (SQLException e) {
                System.err.println("❌ Erreur init position véhicule " + id + ": " + e.getMessage());
            }

            state = new VehicleState(startLat, startLon, caserneLat, caserneLon);
            vehicles.put(id, state);
        }

        double effectiveTargetLat = incidentLat;
        double effectiveTargetLon = incidentLon;

        switch (state.status) {
            case IDLE:
                state.status = VehicleStatus.MOVING_TO_INCIDENT;
                System.out.println(
                        "[VEHICLE] ID:" + id + " - DÉPART vers incident (" + incidentLat + "," + incidentLon + ")");
                updateDbStatusVehicle(conn, id, "En intervention");
                updateDbStatusIntervention(conn, idIntervention, "En route");
                updateDbStatusIncidentFromIntervention(conn, idIntervention, "En cours");

                // Calcul itinéraire OSRM
                state.path = routingService.getRoute(state.lat, state.lon, incidentLat, incidentLon);
                state.pathIndex = 0;
                if (state.path != null) {
                    System.out.println("   -> Itinéraire trouvé : " + state.path.size() + " points");
                } else {
                    System.out.println("   -> Pas d'itinéraire, vol d'oiseau.");
                }
                break;

            case MOVING_TO_INCIDENT:
                effectiveTargetLat = incidentLat;
                effectiveTargetLon = incidentLon;

                if (state.hasArrived(effectiveTargetLat, effectiveTargetLon)) {
                    state.status = VehicleStatus.WAITING_ON_SITE;
                    state.arrivalTime = System.currentTimeMillis();
                    System.out.println("[VEHICLE] ID:" + id + " - ARRIVÉ sur les lieux. Attente 10s...");
                    updateDbStatusIntervention(conn, idIntervention, "Sur lieu");
                    state.path = null;
                }
                break;

            case WAITING_ON_SITE:
                effectiveTargetLat = state.lat;
                effectiveTargetLon = state.lon;

                long timeOnSite = System.currentTimeMillis() - state.arrivalTime;
                boolean shouldReturn = false;

                // Condition 1: Timeout 15 minutes (900000 ms)
                if (timeOnSite >= 900000) { 
                    System.out.println("[VEHICLE] ID:" + id + " - Timeout 15min. Retour caserne...");
                    shouldReturn = true;
                }
                
                // Condition 2: Signal manuel "Retour caserne"
                if ("Retour caserne".equalsIgnoreCase(interventionStatut)) {
                     System.out.println("[VEHICLE] ID:" + id + " - Ordre de retour reçu. Retour caserne...");
                     shouldReturn = true;
                }

                if (shouldReturn) {
                    state.status = VehicleStatus.RETURNING;
                    // On s'assure que le statut est bien mis à jour si c'était un timeout
                    if (!"Retour caserne".equalsIgnoreCase(interventionStatut)) {
                        updateDbStatusIntervention(conn, idIntervention, "Retour caserne");
                    }

                    // Calcul itinéraire Retour
                    state.path = routingService.getRoute(state.lat, state.lon, state.caserneLat, state.caserneLon);
                    state.pathIndex = 0;
                    if (state.path != null) {
                        System.out.println("   -> Itinéraire retour trouvé : " + state.path.size() + " points");
                    }
                }
                break;

            case RETURNING:
                effectiveTargetLat = state.caserneLat;
                effectiveTargetLon = state.caserneLon;

                if (state.hasArrived(effectiveTargetLat, effectiveTargetLon)) {
                    state.status = VehicleStatus.IDLE;
                    System.out.println(
                            "[VEHICLE] ID:" + id + " - RENTRÉ à la caserne. Fin de l'intervention " + idIntervention);

                    closeIntervention(conn, idIntervention);
                    removeVehicleFromIntervention(conn, id, idIntervention);
                    updateDbStatusVehicle(conn, id, "Disponible");
                    updateDbStatusIncidentFromIntervention(conn, idIntervention, "Terminé");

                    vehicles.remove(id);
                    return;
                }
                break;
        }

        moveTowards(state, effectiveTargetLat, effectiveTargetLon, id);
    }

    private void moveTowards(VehicleState state, double targetLat, double targetLon, int id) {
        if (state.path != null && state.pathIndex < state.path.size()) {
            double[] nextPoint = state.path.get(state.pathIndex);
            double dLat = nextPoint[0] - state.lat;
            double dLon = nextPoint[1] - state.lon;
            double dist = Math.sqrt(dLat * dLat + dLon * dLon);

            double routeSpeed = SPEED * 2;

            if (dist <= routeSpeed) {
                state.lat = nextPoint[0];
                state.lon = nextPoint[1];
                state.pathIndex++;
            } else {
                state.lat += (dLat / dist) * routeSpeed;
                state.lon += (dLon / dist) * routeSpeed;
            }
        } else {
            // Fallback
            double dLat = targetLat - state.lat;
            double dLon = targetLon - state.lon;
            double dist = Math.sqrt(dLat * dLat + dLon * dLon);

            if (dist <= SPEED) {
                state.lat = targetLat;
                state.lon = targetLon;
            } else {
                state.lat += (dLat / dist) * SPEED;
                state.lon += (dLon / dist) * SPEED;
            }
        }

        System.out.printf(
                "JSON_OUTPUT: {\"id_vehicule\": %d, \"latitude\": %.4f, \"longitude\": %.4f, \"status\": \"%s\"}%n",
                id, state.lat, state.lon, state.status);

        String serialMsg = id + ";" + state.lat + ";" + state.lon + "\n";
        serialService.send(serialMsg);
    }

    private void updateDbStatusVehicle(Connection conn, int vehicleId, String status) {
        String sql = "UPDATE Vehicule SET statut = ? WHERE id_vehicule = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, vehicleId);
            stmt.executeUpdate();
            System.out.println("   -> DB Update Véhicule " + vehicleId + " : " + status);
        } catch (SQLException e) {
            System.err.println("❌ Erreur update statut véhicule: " + e.getMessage());
        }
    }

    private void updateDbStatusIncidentFromIntervention(Connection conn, int interventionId, String status) {
        String sql = "UPDATE Incident SET statut = ? WHERE id_incident = (SELECT id_incident FROM Intervention WHERE id_intervention = ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, interventionId);
            stmt.executeUpdate();
            System.out.println("   -> DB Update Incident (via Interv " + interventionId + ") : " + status);
        } catch (SQLException e) {
            System.err.println("❌ Erreur update statut incident: " + e.getMessage());
        }
    }

    private void updateDbStatusIntervention(Connection conn, int interventionId, String status) {
        String sql = "UPDATE Intervention SET statut = ? WHERE id_intervention = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, interventionId);
            stmt.executeUpdate();
            System.out.println("   -> DB Update Intervention " + interventionId + " : " + status);
        } catch (SQLException e) {
            System.err.println("❌ Erreur update statut intervention: " + e.getMessage());
        }
    }

    private void closeIntervention(Connection conn, int interventionId) {
        String sqlInter = "UPDATE Intervention SET statut = 'TERMINE', heure_fin = CURRENT_TIMESTAMP WHERE id_intervention = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlInter)) {
            stmt.setInt(1, interventionId);
            stmt.executeUpdate();
            System.out.println("   -> DB Update Intervention " + interventionId + " : TERMINE");
        } catch (SQLException e) {
            System.err.println("❌ Erreur clôture intervention: " + e.getMessage());
        }

        String sqlIncident = "UPDATE Incident SET statut = 'Terminé' WHERE id_incident = (SELECT id_incident FROM Intervention WHERE id_intervention = ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sqlIncident)) {
            stmt.setInt(1, interventionId);
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("   -> DB Update Incident associé : Terminé");
            }
        } catch (SQLException e) {
            System.err.println("❌ Erreur clôture incident: " + e.getMessage());
        }
    }

    private void removeVehicleFromIntervention(Connection conn, int vehicleId, int interventionId) {
        String sql = "DELETE FROM Vehicule_Intervention WHERE id_vehicule = ? AND id_intervention = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, vehicleId);
            stmt.setInt(2, interventionId);
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("   -> DB Véhicule " + vehicleId + " retiré de l'intervention " + interventionId);
            }
        } catch (SQLException e) {
            System.err.println("❌ Erreur suppression lien véhicule/intervention: " + e.getMessage());
        }
    }

    private enum VehicleStatus {
        IDLE, MOVING_TO_INCIDENT, WAITING_ON_SITE, RETURNING
    }

    private static class VehicleState {
        double lat, lon;
        double caserneLat, caserneLon;
        VehicleStatus status = VehicleStatus.IDLE;
        long arrivalTime = 0;

        List<double[]> path = null;
        int pathIndex = 0;

        VehicleState(double lat, double lon, double caserneLat, double caserneLon) {
            this.lat = lat;
            this.lon = lon;
            this.caserneLat = caserneLat;
            this.caserneLon = caserneLon;
        }

        boolean hasArrived(double targetLat, double targetLon) {
            if (path != null) {
                return pathIndex >= path.size();
            }
            return Math.abs(lat - targetLat) < 0.0001 && Math.abs(lon - targetLon) < 0.0001;
        }
    }
}
