package algorithm;

import database.DatabaseQueries;
import models.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.*;

/**
 * Orchestrateur de l'algorithme d'assignation de véhicules
 */
public class VehicleAssigner {
    private static final Logger logger = LoggerFactory.getLogger(VehicleAssigner.class);

    /**
     * Assigne les véhicules optimaux pour une intervention
     * @param incident Incident à traiter
     * @return Résultat de la décision (caserne + véhicules + score)
     * @throws SQLException En cas d'erreur database
     */
    public static DecisionResult assignVehicles(Incident incident) throws SQLException {
        logger.info("Starting vehicle assignment for incident {} (type: {})",
            incident.idIncident(), incident.codeTypeIncident());

        // 1. Récupérer les types de véhicules requis
        List<String> requiredTypes = VehicleRequirementMapper.getRequiredVehicleTypes(
            incident.codeTypeIncident()
        );

        if (requiredTypes.isEmpty()) {
            logger.error("No vehicle requirement mapping for incident type: {}",
                incident.codeTypeIncident());
            throw new IllegalStateException("Unknown incident type: " + incident.codeTypeIncident());
        }

        logger.info("Required vehicle types for {}: {}", incident.codeTypeIncident(), requiredTypes);

        // 2. Récupérer toutes les casernes avec véhicules disponibles
        List<Caserne> casernes = DatabaseQueries.getCasernesWithAvailableVehicles();

        if (casernes.isEmpty()) {
            logger.error("No casernes found in database");
            throw new IllegalStateException("No casernes available");
        }

        // 3. Récupérer le mapping type_engin (pour conversion nom -> ID)
        Map<String, Integer> typeMapping = DatabaseQueries.getTypeEnginMapping();

        // 4. Scorer et filtrer les casernes
        List<ScoredCaserne> scoredCasernes = new ArrayList<>();

        for (Caserne caserne : casernes) {
            // Vérifier si la caserne a tous les véhicules requis
            boolean hasAllTypes;
            List<Integer> assignedVehicleIds;

            if (VehicleRequirementMapper.isAlternativeChoice(incident.codeTypeIncident())) {
                // SAP : besoin d'UN véhicule parmi les types autorisés
                assignedVehicleIds = selectAlternativeVehicle(caserne, requiredTypes, typeMapping);
                hasAllTypes = !assignedVehicleIds.isEmpty();
            } else {
                // Autres types : besoin d'UN véhicule de CHAQUE type
                assignedVehicleIds = selectVehiclesForTypes(caserne, requiredTypes, typeMapping);
                hasAllTypes = assignedVehicleIds.size() == requiredTypes.size();
            }

            if (!hasAllTypes) {
                logger.debug("Caserne {} does not have all required vehicle types",
                    caserne.nomCaserne());
                continue;
            }

            // Calculer distance et score
            double distance = CaserneScorer.calculateDistance(
                caserne.latitude(), caserne.longitude(),
                incident.latitude(), incident.longitude()
            );

            double score = CaserneScorer.calculateScore(distance, incident.niveauUrgence());

            scoredCasernes.add(new ScoredCaserne(caserne, score, distance, assignedVehicleIds));

            logger.info("Caserne {} scored: score={:.2f}, distance={:.2f} km, vehicles={}",
                caserne.nomCaserne(), score, distance, assignedVehicleIds);
        }

        // 5. Vérifier qu'on a au moins une caserne éligible
        if (scoredCasernes.isEmpty()) {
            logger.error("No caserne has all required vehicle types available for incident {}",
                incident.idIncident());
            throw new IllegalStateException(
                "No available caserne with required vehicles for incident " + incident.idIncident()
            );
        }

        // 6. Trier par score décroissant et sélectionner la meilleure
        scoredCasernes.sort((a, b) -> Double.compare(b.score, a.score));
        ScoredCaserne best = scoredCasernes.get(0);

        logger.info("Selected caserne: {} (score={:.2f}, distance={:.2f} km, vehicles={})",
            best.caserne.nomCaserne(), best.score, best.distance, best.assignedVehicleIds);

        return new DecisionResult(
            incident.idIncident(),
            best.caserne.idCaserne(),
            best.assignedVehicleIds,
            best.score,
            best.distance
        );
    }

    /**
     * Sélectionne UN véhicule de CHAQUE type requis
     * Utilisé pour les types d'incidents normaux (INC, AVP, etc.)
     */
    private static List<Integer> selectVehiclesForTypes(
            Caserne caserne,
            List<String> requiredTypes,
            Map<String, Integer> typeMapping) {

        List<Integer> selectedIds = new ArrayList<>();
        Set<String> foundTypes = new HashSet<>();

        for (Vehicule v : caserne.vehiculesDisponibles()) {
            for (String requiredType : requiredTypes) {
                // Vérifier si ce véhicule correspond au type requis
                if (v.nomTypeEngin().equals(requiredType) && !foundTypes.contains(requiredType)) {
                    selectedIds.add(v.idVehicule());
                    foundTypes.add(requiredType);
                    break;
                }
            }

            // Si on a trouvé tous les types, on peut arrêter
            if (foundTypes.size() == requiredTypes.size()) {
                break;
            }
        }

        return selectedIds;
    }

    /**
     * Sélectionne UN véhicule parmi les types autorisés
     * Utilisé pour SAP (VSAV OU VRM OU VL)
     */
    private static List<Integer> selectAlternativeVehicle(
            Caserne caserne,
            List<String> alternativeTypes,
            Map<String, Integer> typeMapping) {

        // Chercher le premier véhicule qui correspond à un des types autorisés
        for (String type : alternativeTypes) {
            for (Vehicule v : caserne.vehiculesDisponibles()) {
                if (v.nomTypeEngin().equals(type)) {
                    return List.of(v.idVehicule());
                }
            }
        }

        // Aucun véhicule trouvé
        return List.of();
    }

    /**
     * Classe interne pour stocker une caserne avec son score
     */
    private static class ScoredCaserne {
        final Caserne caserne;
        final double score;
        final double distance;
        final List<Integer> assignedVehicleIds;

        ScoredCaserne(Caserne caserne, double score, double distance, List<Integer> assignedVehicleIds) {
            this.caserne = caserne;
            this.score = score;
            this.distance = distance;
            this.assignedVehicleIds = assignedVehicleIds;
        }
    }
}
