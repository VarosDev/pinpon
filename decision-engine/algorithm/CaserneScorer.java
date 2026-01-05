package algorithm;

import java.util.Map;

/**
 * Classe de calcul de distance et scoring des casernes
 */
public class CaserneScorer {

    // Coefficients de priorité définis par l'utilisateur
    private static final Map<String, Double> PRIORITY_COEFFICIENTS = Map.of(
        "Critique", 5.0,
        "Urgent",   3.0,
        "Normal",   1.5,
        "Faible",   1.0,
        "Test",     0.5
    );

    /**
     * Calcule la distance "à vol d'oiseau" entre deux points GPS (formule de Haversine)
     * @param lat1 Latitude point 1 (degrés)
     * @param lon1 Longitude point 1 (degrés)
     * @param lat2 Latitude point 2 (degrés)
     * @param lon2 Longitude point 2 (degrés)
     * @return Distance en kilomètres
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int EARTH_RADIUS_KM = 6371;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Calcule le score d'une caserne pour une intervention
     * Formule : (100 / max(distance, 0.1)) × coefficient_priorité
     * @param distance Distance en km entre caserne et incident
     * @param niveauUrgence Niveau d'urgence de l'intervention (Critique, Urgent, etc.)
     * @return Score de la caserne (plus élevé = meilleur)
     */
    public static double calculateScore(double distance, String niveauUrgence) {
        // Éviter division par zéro pour incidents sur place
        double effectiveDistance = Math.max(distance, 0.1);

        // Récupérer coefficient de priorité (défaut = 1.0)
        double priorityCoeff = PRIORITY_COEFFICIENTS.getOrDefault(niveauUrgence, 1.0);

        return (100.0 / effectiveDistance) * priorityCoeff;
    }
}
