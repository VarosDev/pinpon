package database;

import models.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseQueries {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseQueries.class);

    /**
     * Récupère les détails d'un incident par son ID avec type et priorité
     */
    public static Incident getIncidentById(int idIncident) throws SQLException {
        String sql = """
            SELECT
                i.id_incident, i.description, i.adresse_sinistre,
                i.id_type_incident, i.statut,
                i.latitude, i.longitude,
                ti.code_sinistre,
                COALESCE(inter.id_priorite, 3) AS id_priorite,
                COALESCE(p.niveau_urgence, 'Normal') AS niveau_urgence
            FROM Incident i
            JOIN Type_incident ti ON i.id_type_incident = ti.id_type_incident
            LEFT JOIN Intervention inter ON i.id_incident = inter.id_incident
            LEFT JOIN Priorite p ON inter.id_priorite = p.id_priorite
            WHERE i.id_incident = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idIncident);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Incident incident = new Incident(
                    rs.getInt("id_incident"),
                    rs.getString("description"),
                    rs.getString("adresse_sinistre"),
                    rs.getInt("id_type_incident"),
                    rs.getString("statut"),
                    rs.getDouble("latitude"),
                    rs.getDouble("longitude"),
                    rs.getString("code_sinistre"),
                    rs.getInt("id_priorite"),
                    rs.getString("niveau_urgence")
                );
                logger.info("Retrieved incident: id={}, type={}, priority={}, coords=({},{})",
                    idIncident, incident.codeTypeIncident(), incident.niveauUrgence(),
                    incident.latitude(), incident.longitude());
                return incident;
            } else {
                logger.error("Incident not found: id={}", idIncident);
                throw new SQLException("Incident not found: " + idIncident);
            }
        }
    }

    /**
     * Récupère toutes les casernes avec leurs véhicules disponibles
     */
    public static List<Caserne> getCasernesWithAvailableVehicles() throws SQLException {
        Map<Integer, Caserne> caserneMap = new HashMap<>();
        Map<Integer, List<Vehicule>> vehiculeMap = new HashMap<>();

        String sql = """
            SELECT
                c.id_caserne, c.nom_caserne, c.latitude, c.longitude,
                v.id_vehicule, v.immatriculation, v.id_type_engin,
                v.statut, v.id_caserne AS v_caserne,
                te.nom AS type_engin_nom
            FROM Caserne c
            LEFT JOIN Vehicule v ON c.id_caserne = v.id_caserne AND v.statut = 'Disponible'
            LEFT JOIN Type_engin te ON v.id_type_engin = te.id_engin
            ORDER BY c.id_caserne
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int idCaserne = rs.getInt("id_caserne");

                // Créer caserne si elle n'existe pas
                if (!caserneMap.containsKey(idCaserne)) {
                    vehiculeMap.put(idCaserne, new ArrayList<>());
                    Caserne caserne = new Caserne(
                        idCaserne,
                        rs.getString("nom_caserne"),
                        rs.getDouble("latitude"),
                        rs.getDouble("longitude"),
                        vehiculeMap.get(idCaserne)
                    );
                    caserneMap.put(idCaserne, caserne);
                }

                // Ajouter véhicule s'il existe
                int idVehicule = rs.getInt("id_vehicule");
                if (!rs.wasNull()) {
                    String nomTypeEngin = rs.getString("type_engin_nom");
                    // Extraire l'abréviation (ex: "VSAV" de "Véhicule de Secours (VSAV)")
                    String abbreviation = extractAbbreviation(nomTypeEngin);

                    Vehicule vehicule = new Vehicule(
                        idVehicule,
                        rs.getString("immatriculation"),
                        rs.getInt("id_type_engin"),
                        rs.getString("statut"),
                        idCaserne,
                        abbreviation
                    );
                    vehiculeMap.get(idCaserne).add(vehicule);
                }
            }

            List<Caserne> casernes = new ArrayList<>(caserneMap.values());
            logger.info("Retrieved {} casernes with available vehicles", casernes.size());

            // Log détaillé pour debug
            for (Caserne c : casernes) {
                logger.debug("Caserne {}: {} véhicules disponibles",
                    c.nomCaserne(), c.vehiculesDisponibles().size());
            }

            return casernes;
        }
    }

    /**
     * Récupère le mapping type_engin : abréviation -> ID
     */
    public static Map<String, Integer> getTypeEnginMapping() throws SQLException {
        Map<String, Integer> mapping = new HashMap<>();

        String sql = "SELECT id_engin, nom FROM Type_engin";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String nom = rs.getString("nom");
                int idEngin = rs.getInt("id_engin");

                // Extraire l'abréviation (ex: "VSAV" de "Véhicule de Secours (VSAV)")
                String abbreviation = extractAbbreviation(nom);
                mapping.put(abbreviation, idEngin);
            }

            logger.info("Loaded type_engin mapping: {}", mapping);
            return mapping;
        }
    }

    /**
     * Extrait l'abréviation d'un nom de type de véhicule
     * Exemple: "Véhicule de Secours (VSAV)" -> "VSAV"
     */
    private static String extractAbbreviation(String fullName) {
        if (fullName == null) return null;

        // Chercher texte entre parenthèses
        int start = fullName.indexOf('(');
        int end = fullName.indexOf(')');

        if (start != -1 && end != -1 && end > start) {
            return fullName.substring(start + 1, end).trim();
        }

        // Si pas de parenthèses, utiliser le nom complet
        return fullName.trim();
    }
}
