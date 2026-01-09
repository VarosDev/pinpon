package modules;

import core.DatabaseManager;
import services.SerialService; // Import SerialService
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class VehicleManager {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Map<Integer, VehicleState> vehicles = new HashMap<>();
    private static final double SPEED = 0.001; // Degrés par tick (~100m)
    private final SerialService serialService;

    public VehicleManager() {
        // Init SerialService
        String serialPort = System.getenv().getOrDefault("SERIAL_PORT", "COM3");
        this.serialService = new SerialService(serialPort);
    }

    public void start() {
        System.out.println("[VEHICLE] Démarrage du gestionnaire de véhicules...");

        // Connexion Série
        if (serialService.connect()) {
            System.out.println("✅ Série connecté (" + System.getenv().getOrDefault("SERIAL_PORT", "COM3") + ")");
        } else {
            System.out.println("⚠️ Série non connecté (Mode simulation sans matériel)");
        }

        // Rafraichissement toutes les 3 secondes comme demande
        scheduler.scheduleAtFixedRate(this::tick, 0, 3000, TimeUnit.MILLISECONDS);
    }

    private void tick() {
        // NE PAS utiliser try-with-resources sur la connexion partagée (sinon elle se
        // ferme pour tout le monde)
        try {
            Connection conn = DatabaseManager.getInstance().getConnection();
            // 1. Récupérer les véhicules assignés à une intervention active
            // On joint Vehicule_Intervention -> Intervention -> Incident pour avoir la
            // cible
            String query = """
                        SELECT vi.id_vehicule, i.id_intervention, inc.latitude as target_lat, inc.longitude as target_lon
                        FROM Vehicule_Intervention vi
                        JOIN Intervention i ON vi.id_intervention = i.id_intervention
                        JOIN Incident inc ON i.id_incident = inc.id_incident
                        WHERE i.statut != 'TERMINE'
                    """;

            try (PreparedStatement stmt = conn.prepareStatement(query);
                    ResultSet rs = stmt.executeQuery()) {

                // int count = 0;
                while (rs.next()) {
                    int id = rs.getInt("id_vehicule");
                    int idIntervention = rs.getInt("id_intervention");
                    double targetLat = rs.getDouble("target_lat");
                    double targetLon = rs.getDouble("target_lon");

                    updateVehicle(conn, id, idIntervention, targetLat, targetLon);
                    // count++;
                }
                // System.out.println("[VEHICLE] Récupération BDD - " + count + " véhicules en
                // intervention");
            }

        } catch (SQLException e) {
            System.err.println("❌ Erreur SQL VehicleManager: " + e.getMessage());
        }
    }

    private void updateVehicle(Connection conn, int id, int idIntervention, double incidentLat, double incidentLon) {
        VehicleState state = vehicles.get(id);

        if (state == null) {
            // Initialisation de la position et de la caserne de rattachement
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
                        // On suppose que le véhicule démarre à la caserne s'il n'est pas déjà suivi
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

        // --- Machine à états ---

        double effectiveTargetLat = incidentLat;
        double effectiveTargetLon = incidentLon;

        switch (state.status) {
            case IDLE:
                // Transition vers intervention si on est appelé (déjà filtré par la query
                // appelante)
                state.status = VehicleStatus.MOVING_TO_INCIDENT;
                System.out.println(
                        "[VEHICLE] ID:" + id + " - DÉPART vers incident (" + incidentLat + "," + incidentLon + ")");
                updateDbStatusVehicle(conn, id, "En intervention"); // Update DB
                updateDbStatusIntervention(conn, idIntervention, "En route");
                break;

            case MOVING_TO_INCIDENT:
                effectiveTargetLat = incidentLat;
                effectiveTargetLon = incidentLon;

                if (state.hasArrived(effectiveTargetLat, effectiveTargetLon)) {
                    state.status = VehicleStatus.WAITING_ON_SITE;
                    state.arrivalTime = System.currentTimeMillis();
                    System.out.println("[VEHICLE] ID:" + id + " - ARRIVÉ sur les lieux. Attente 10s...");
                    updateDbStatusIntervention(conn, idIntervention, "Sur lieu"); // Update Intervention
                }
                break;

            case WAITING_ON_SITE:
                // On reste sur place
                effectiveTargetLat = state.lat;
                effectiveTargetLon = state.lon;

                long timeOnSite = System.currentTimeMillis() - state.arrivalTime;
                if (timeOnSite >= 10000) { // 10 secondes
                    state.status = VehicleStatus.RETURNING;
                    System.out.println("[VEHICLE] ID:" + id + " - MISSION TERMINÉE. Retour caserne...");
                    updateDbStatusIntervention(conn, idIntervention, "Retour caserne");
                }
                break;

            case RETURNING:
                effectiveTargetLat = state.caserneLat;
                effectiveTargetLon = state.caserneLon;

                if (state.hasArrived(effectiveTargetLat, effectiveTargetLon)) {
                    state.status = VehicleStatus.IDLE;
                    System.out.println(
                            "[VEHICLE] ID:" + id + " - RENTRÉ à la caserne. Fin de l'intervention " + idIntervention);

                    // Actions finales en BDD
                    closeIntervention(conn, idIntervention);
                    removeVehicleFromIntervention(conn, id, idIntervention);
                    updateDbStatusVehicle(conn, id, "Disponible");
                    updateDbStatusIncidentFromIntervention(conn, idIntervention, "Terminé");
                    // On peut retirer le véhicule du suivi local
                    vehicles.remove(id);
                    return;
                }
                break;
        }

        // --- Mouvement ---
        moveTowards(state, effectiveTargetLat, effectiveTargetLon, id);
    }

    private void moveTowards(VehicleState state, double targetLat, double targetLon, int id) {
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

        // Output JSON
        System.out.printf(
                "JSON_OUTPUT: {\"id_vehicule\": %d, \"latitude\": %.4f, \"longitude\": %.4f, \"status\": \"%s\"}%n",
                id, state.lat, state.lon, state.status);

        // Envoi Série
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

    // Nouvelle méthode pour modifier le statut d'un incident via l'ID intervention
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
        // 1. Mettre statut TERMINE et heure_fin de l'intervention
        String sqlInter = "UPDATE Intervention SET statut = 'TERMINE', heure_fin = CURRENT_TIMESTAMP WHERE id_intervention = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlInter)) {
            stmt.setInt(1, interventionId);
            stmt.executeUpdate();
            System.out.println("   -> DB Update Intervention " + interventionId + " : TERMINE");
        } catch (SQLException e) {
            System.err.println("❌ Erreur clôture intervention: " + e.getMessage());
        }

        // 2. Mettre statut Terminé de l'incident lié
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

        VehicleState(double lat, double lon, double caserneLat, double caserneLon) {
            this.lat = lat;
            this.lon = lon;
            this.caserneLat = caserneLat;
            this.caserneLon = caserneLon;
        }

        boolean hasArrived(double targetLat, double targetLon) {
            return Math.abs(lat - targetLat) < 0.0001 && Math.abs(lon - targetLon) < 0.0001;
        }
    }
}
