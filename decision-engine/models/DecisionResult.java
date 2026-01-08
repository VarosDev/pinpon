package models;

import java.util.List;
import java.util.Map;

public record DecisionResult(
    int idIncident,
    int idCaserneChoisie,
    List<Integer> idsVehiculesAssignes,
    double score,
    double distance,
    Map<Integer, List<Integer>> vehiculesByCaserne  // Map: id_caserne -> liste de véhicules
) {
    /**
     * Constructeur de compatibilité pour caserne unique
     */
    public DecisionResult(
        int idIncident,
        int idCaserneChoisie,
        List<Integer> idsVehiculesAssignes,
        double score,
        double distance
    ) {
        this(
            idIncident,
            idCaserneChoisie,
            idsVehiculesAssignes,
            score,
            distance,
            Map.of(idCaserneChoisie, idsVehiculesAssignes)
        );
    }

    /**
     * Indique si cette décision implique plusieurs casernes
     */
    public boolean isMultiCaserne() {
        return vehiculesByCaserne.size() > 1;
    }

    /**
     * Retourne le nombre de casernes impliquées
     */
    public int getCaserneCount() {
        return vehiculesByCaserne.size();
    }
}
