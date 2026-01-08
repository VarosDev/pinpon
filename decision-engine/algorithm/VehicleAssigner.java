package algorithm;

import database.DatabaseQueries;
import models.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Orchestrateur de l'algorithme d'assignation de véhicules
 */
public class VehicleAssigner {
    private static final Logger logger = LoggerFactory.getLogger(VehicleAssigner.class);

    /**
     * Assigne les véhicules optimaux pour une intervention
     * Retourne Optional.empty() si aucun véhicule n'est disponible (au lieu de lancer une exception)
     * @param incident Incident à traiter
     * @return Résultat de la décision (caserne + véhicules + score) ou Optional.empty()
     * @throws SQLException En cas d'erreur database
     */
    public static Optional<DecisionResult> assignVehicles(Incident incident) throws SQLException {
        logger.info("Starting vehicle assignment for incident {} (type: {})",
            incident.idIncident(), incident.codeTypeIncident());

        // 1. Récupérer les types de véhicules requis
        List<String> requiredTypes = VehicleRequirementMapper.getRequiredVehicleTypes(
            incident.codeTypeIncident()
        );

        if (requiredTypes.isEmpty()) {
            logger.error("No vehicle requirement mapping for incident type: {}",
                incident.codeTypeIncident());
            return Optional.empty();
        }

        logger.info("Required vehicle types for {}: {}", incident.codeTypeIncident(), requiredTypes);

        // 2. Récupérer toutes les casernes avec véhicules disponibles
        List<Caserne> casernes = DatabaseQueries.getCasernesWithAvailableVehicles();

        if (casernes.isEmpty()) {
            logger.warn("No casernes found in database");
            return Optional.empty();
        }

        // 3. Récupérer le mapping type_engin (pour conversion nom -> ID)
        Map<String, Integer> typeMapping = DatabaseQueries.getTypeEnginMapping();

        // 4. STRATÉGIE 1: Essayer d'abord avec une seule caserne (plus rapide)
        Optional<DecisionResult> singleCaserneResult =
            trySingleCaserneAssignment(incident, casernes, requiredTypes, typeMapping);

        if (singleCaserneResult.isPresent()) {
            DecisionResult result = singleCaserneResult.get();
            logger.info("✓ Single-caserne assignment successful: {} (score={}, distance={} km)",
                result.idCaserneChoisie(), result.score(), result.distance());
            return singleCaserneResult;
        }

        // 5. STRATÉGIE 2: Essayer avec plusieurs casernes
        logger.info("No single caserne has all vehicles, trying multi-caserne assignment...");
        Optional<DecisionResult> multiCaserneResult =
            tryMultiCaserneAssignment(incident, casernes, requiredTypes, typeMapping);

        if (multiCaserneResult.isPresent()) {
            DecisionResult result = multiCaserneResult.get();
            logger.info("✓ Multi-caserne assignment successful: {} casernes, {} vehicles",
                result.getCaserneCount(), result.idsVehiculesAssignes().size());
            return multiCaserneResult;
        }

        // 6. Aucune solution trouvée - retourner empty au lieu de crasher
        logger.warn("✗ No vehicles available for incident {} (type: {}, priority: {})",
            incident.idIncident(), incident.codeTypeIncident(), incident.niveauUrgence());
        return Optional.empty();
    }

    /**
     * STRATÉGIE 1: Tente d'assigner tous les véhicules depuis UNE SEULE caserne
     */
    private static Optional<DecisionResult> trySingleCaserneAssignment(
            Incident incident,
            List<Caserne> casernes,
            List<String> requiredTypes,
            Map<String, Integer> typeMapping) {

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

            logger.debug("Caserne {} scored: score={}, distance={} km, vehicles={}",
                caserne.nomCaserne(), score, distance, assignedVehicleIds);
        }

        if (scoredCasernes.isEmpty()) {
            return Optional.empty();
        }

        // Trier par score décroissant et sélectionner la meilleure
        scoredCasernes.sort((a, b) -> Double.compare(b.score, a.score));
        ScoredCaserne best = scoredCasernes.get(0);

        return Optional.of(new DecisionResult(
            incident.idIncident(),
            best.caserne.idCaserne(),
            best.assignedVehicleIds,
            best.score,
            best.distance
        ));
    }

    /**
     * STRATÉGIE 2: Tente d'assigner des véhicules depuis PLUSIEURS casernes
     */
    private static Optional<DecisionResult> tryMultiCaserneAssignment(
            Incident incident,
            List<Caserne> casernes,
            List<String> requiredTypes,
            Map<String, Integer> typeMapping) {

        // Pour les incidents avec choix alternatif (SAP), on ne peut pas combiner
        if (VehicleRequirementMapper.isAlternativeChoice(incident.codeTypeIncident())) {
            return Optional.empty();
        }

        // Map pour stocker les véhicules sélectionnés par type
        Map<String, VehicleSelection> selectedByType = new HashMap<>();

        // Pour chaque type de véhicule requis, trouver la caserne la plus proche qui en a un
        for (String requiredType : requiredTypes) {
            VehicleSelection bestForType = null;
            double bestDistance = Double.MAX_VALUE;

            for (Caserne caserne : casernes) {
                // Chercher un véhicule de ce type dans cette caserne
                Optional<Vehicule> vehicule = caserne.vehiculesDisponibles().stream()
                    .filter(v -> v.nomTypeEngin().equals(requiredType))
                    .findFirst();

                if (vehicule.isPresent()) {
                    double distance = CaserneScorer.calculateDistance(
                        caserne.latitude(), caserne.longitude(),
                        incident.latitude(), incident.longitude()
                    );

                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestForType = new VehicleSelection(
                            caserne,
                            vehicule.get(),
                            distance
                        );
                    }
                }
            }

            if (bestForType == null) {
                // Ce type de véhicule n'est disponible nulle part
                logger.debug("No available vehicle of type {} found in any caserne", requiredType);
                return Optional.empty();
            }

            selectedByType.put(requiredType, bestForType);
        }

        // On a trouvé tous les véhicules nécessaires, construire le résultat
        Map<Integer, List<Integer>> vehiculesByCaserne = new HashMap<>();
        List<Integer> allVehicleIds = new ArrayList<>();
        double totalDistance = 0;

        for (VehicleSelection selection : selectedByType.values()) {
            int caserneId = selection.caserne.idCaserne();
            int vehiculeId = selection.vehicule.idVehicule();

            vehiculesByCaserne.computeIfAbsent(caserneId, k -> new ArrayList<>())
                .add(vehiculeId);
            allVehicleIds.add(vehiculeId);
            totalDistance += selection.distance;
        }

        // Calculer la distance moyenne
        double avgDistance = totalDistance / selectedByType.size();

        // Calculer le score (pénalité pour multi-casernes)
        double baseScore = CaserneScorer.calculateScore(avgDistance, incident.niveauUrgence());
        double multiCasernePenalty = 0.8; // 20% de pénalité pour coordination multi-casernes
        double finalScore = baseScore * multiCasernePenalty;

        // La caserne principale est celle qui fournit le plus de véhicules
        int mainCaserneId = vehiculesByCaserne.entrySet().stream()
            .max(Comparator.comparingInt(e -> e.getValue().size()))
            .map(Map.Entry::getKey)
            .orElseThrow();

        logger.info("Multi-caserne assignment: {} casernes involved, avg distance: {} km",
            vehiculesByCaserne.size(), avgDistance);

        return Optional.of(new DecisionResult(
            incident.idIncident(),
            mainCaserneId,
            allVehicleIds,
            finalScore,
            avgDistance,
            vehiculesByCaserne
        ));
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
     * Classe interne pour stocker une sélection de véhicule avec sa caserne et distance
     */
    private static class VehicleSelection {
        final Caserne caserne;
        final Vehicule vehicule;
        final double distance;

        VehicleSelection(Caserne caserne, Vehicule vehicule, double distance) {
            this.caserne = caserne;
            this.vehicule = vehicule;
            this.distance = distance;
        }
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
