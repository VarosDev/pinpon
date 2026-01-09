package modules;

import core.DatabaseManager;
import services.LocationService; // On réutilise le service existant
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IncidentSimulator {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final LocationService locationService = new LocationService();
    private final Random random = new Random();
    private final int intervalMs;

    public IncidentSimulator(int intervalMs) {
        this.intervalMs = intervalMs;
        // On initialise le service de localisation (copié de l'ancien système pour
        // garder la logique "réaliste")
        locationService.initialize();
    }

    private int incidentCount = 0;
    private static final int MAX_INCIDENTS = 5;

    public void start() {
        System.out.println("[INCIDENT] Démarrage du simulateur d'incidents (Max: " + MAX_INCIDENTS + ")...");
        scheduler.scheduleAtFixedRate(this::generateIncident, 0, intervalMs, TimeUnit.MILLISECONDS);
    }

    private void generateIncident() {
        if (incidentCount >= MAX_INCIDENTS) {
            // System.out.println("🛑 Max incidents atteints (" + MAX_INCIDENTS + ").
            // Pause.");
            return;
        }

        try {
            Connection conn = DatabaseManager.getInstance().getConnection(); // Pas de try-with-resources ici !

            // 1. Choisir un type d'incident (1-7)
            int typeId = 1 + random.nextInt(7);

            // 2. Trouver une position réaliste
            LocationService.Location loc = locationService.getRandomLocation(typeId);

            // 3. Insérer Incident
            String sqlIncident = "INSERT INTO Incident (description, adresse_sinistre, heure_appel, id_type_incident, statut, latitude, longitude) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_incident";

            int incidentId = -1;
            try (PreparedStatement stmt = conn.prepareStatement(sqlIncident)) {
                stmt.setString(1, "Incident simulé Java - Type " + typeId);
                stmt.setString(2, loc.address);
                stmt.setTimestamp(3, Timestamp.from(Instant.now()));
                stmt.setInt(4, typeId);
                stmt.setString(5, "En attente"); // Statut initial
                stmt.setDouble(6, loc.latitude);
                stmt.setDouble(7, loc.longitude);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        incidentId = rs.getInt(1);
                    }
                }
            }

            if (incidentId != -1) {
                incidentCount++;
                System.out.println("[INCIDENT] Créé ID:" + incidentId + " à " + loc.address + " (" + incidentCount + "/"
                        + MAX_INCIDENTS + ")");

                // 4. Créer Intervention (selon la demande "Insérer en BDD dans table
                // intervention")
                // On crée une intervention "En attente" sans véhicule pour commencer
                String sqlInterv = "INSERT INTO Intervention (id_incident, statut, heure_debut, id_priorite) VALUES (?, ?, ?, ?) RETURNING id_intervention";
                try (PreparedStatement stmt = conn.prepareStatement(sqlInterv)) {
                    stmt.setInt(1, incidentId);
                    stmt.setString(2, "En attente");
                    stmt.setTimestamp(3, Timestamp.from(Instant.now()));
                    stmt.setInt(4, 1 + random.nextInt(3)); // Priorité 1-3

                    stmt.execute();
                    System.out.println("[INTERVENTION] Initialisée pour incident " + incidentId);
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur IncidentSimulator: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
