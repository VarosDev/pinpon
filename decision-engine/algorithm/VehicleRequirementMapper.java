package algorithm;

import java.util.List;
import java.util.Map;

/**
 * Mapper des règles métier : type d'incident -> types de véhicules requis
 */
public class VehicleRequirementMapper {

    // Règles métier définies par l'utilisateur
    private static final Map<String, List<String>> REQUIREMENTS = Map.of(
        "SAP",   List.of("VSAV", "VRM", "VL"),  // Secours à personnes : 1 au choix parmi 3
        "INC",   List.of("FPT", "EPA"),         // Incendies : 1 FPT + 1 EPA
        "AVP",   List.of("VSAV", "FPT"),        // Accident : 1 VSAV + 1 FPT
        "TECH",  List.of("EPA", "FPT"),         // Risques technologiques : 1 EPA + 1 FPT
        "SAUV",  List.of("VSR", "FPT"),         // Sauvetages : 1 VSR + 1 FPT
        "INFRA", List.of("VSR"),                // Infrastructures : 1 VSR
        "ENV",   List.of("FPT", "VSR"),         // Environnement : 1 FPT + 1 VSR
        "TEST",  List.of("VRM", "VL")           // Tests : 1 VRM + 1 VL
    );

    /**
     * Récupère la liste des types de véhicules requis pour un type d'incident
     * @param codeTypeIncident Code du type d'incident (SAP, INC, AVP, etc.)
     * @return Liste des types de véhicules requis
     */
    public static List<String> getRequiredVehicleTypes(String codeTypeIncident) {
        return REQUIREMENTS.getOrDefault(codeTypeIncident, List.of());
    }

    /**
     * Vérifie si le type d'incident permet un choix alternatif de véhicule
     * (ex: SAP nécessite VSAV OU VRM OU VL, pas tous les 3)
     * @param codeTypeIncident Code du type d'incident
     * @return true si choix alternatif, false si tous les types sont requis
     */
    public static boolean isAlternativeChoice(String codeTypeIncident) {
        return "SAP".equals(codeTypeIncident);
    }
}
