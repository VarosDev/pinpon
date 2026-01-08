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
                    double targetLat = rs.getDouble("target_lat");
                    double targetLon = rs.getDouble("target_lon");

                    updateVehicle(conn, id, targetLat, targetLon);
                    // count++;
                }
                // System.out.println("[VEHICLE] Récupération BDD - " + count + " véhicules en
                // intervention");
            }

        } catch (SQLException e) {
            System.err.println("❌ Erreur SQL VehicleManager: " + e.getMessage());
        }
    }

    private void updateVehicle(Connection conn, int id, double targetLat, double targetLon) {
        VehicleState state = vehicles.get(id);

        if (state == null) {
            // Initialisation de la position : Caserne ou défaut
            double startLat = 45.75;
            double startLon = 4.85;

            String query = "SELECT c.latitude, c.longitude FROM Vehicule v JOIN Caserne c ON v.id_caserne = c.id_caserne WHERE v.id_vehicule = ?";
            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setInt(1, id);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        startLat = rs.getDouble("latitude");
                        startLon = rs.getDouble("longitude");
                        System.out.println(
                                "[VEHICLE] ID:" + id + " - Init position caserne: " + startLat + "," + startLon);
                    }
                }
            } catch (SQLException e) {
                System.err.println("❌ Erreur init position véhicule " + id + ": " + e.getMessage());
            }

            state = new VehicleState(startLat, startLon);
            vehicles.put(id, state);
        }

        if (state.hasArrived(targetLat, targetLon)) {
            if (!state.arrivedLogged) {
                System.out.println("[VEHICLE] ID:" + id + " - ARRIVÉ à destination");
                state.arrivedLogged = true;
            }
            return;
        }

        // Logique de déplacement (Interpolation simple)
        if (!state.started) {
            System.out.println("[VEHICLE] ID:" + id + " - Trajet: (" + state.lat + "," + state.lon + ") -> ("
                    + targetLat + "," + targetLon + ")");
            state.started = true;
        }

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

        System.out.println("[VEHICLE] ID:" + id + " - Position: (" + String.format("%.4f", state.lat) + ","
                + String.format("%.4f", state.lon) + ")");

        // Output JSON formaté (pour WebSocket/SSE éventuel)
        System.out.printf("JSON_OUTPUT: {\"id_vehicule\": %d, \"latitude\": %.4f, \"longitude\": %.4f}%n", id,
                state.lat, state.lon);

        // Envoi Série
        // Format simple : ID;LAT;LON
        String serialMsg = id + ";" + state.lat + ";" + state.lon + "\n";
        serialService.send(serialMsg);

        // Reset arrived flag if we moved
        state.arrivedLogged = false;
    }

    private static class VehicleState {
        double lat, lon;
        boolean started = false;
        boolean arrivedLogged = false;

        VehicleState(double lat, double lon) {
            this.lat = lat;
            this.lon = lon;
        }

        boolean hasArrived(double targetLat, double targetLon) {
            return Math.abs(lat - targetLat) < 0.0001 && Math.abs(lon - targetLon) < 0.0001;
        }
    }
}
