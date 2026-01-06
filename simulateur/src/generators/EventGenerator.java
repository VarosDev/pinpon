package generators;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;

/**
 * Générateur d'événements (incidents) pour la simulation.
 * Génère des incidents aléatoires avec des types, descriptions et localisations variées.
 */
public class EventGenerator {

    private final Random random = new Random();
    private int incidentCount = 0;

    // Types d'incidents disponibles (correspondant à la table Type_incident)
    private static final int[] TYPE_INCIDENT_IDS = {1, 2, 3, 4, 5, 6, 7};
    private static final String[] TYPE_CODES = {"SAP", "AVP", "INC", "TECH", "SAUV", "INFRA", "ENV"};

    // Descriptions d'incidents par type
    private static final String[][] DESCRIPTIONS = {
        // SAP - Secours à personnes (id=1)
        {"Personne inconsciente", "Malaise cardiaque", "Chute d'une personne âgée", "Difficultés respiratoires", "Personne blessée"},
        // AVP - Accident (id=2)
        {"Accident de la route avec blessés", "Collision entre deux véhicules", "Renversement d'un piéton", "Accident de moto", "Carambolage sur autoroute"},
        // INC - Incendies (id=3)
        {"Feu d'appartement", "Incendie dans un entrepôt", "Feu de véhicule", "Incendie dans un immeuble", "Feu de poubelles"},
        // TECH - Risques technologiques (id=4)
        {"Fuite de gaz signalée", "Odeur suspecte de produit chimique", "Déversement de matière dangereuse", "Incident industriel"},
        // SAUV - Sauvetages (id=5)
        {"Personne coincée dans ascenseur", "Animal en danger", "Personne bloquée sur un toit", "Sauvetage aquatique"},
        // INFRA - Infrastructures (id=6)
        {"Effondrement partiel de bâtiment", "Rupture de canalisation", "Câble électrique tombé", "Inondation de cave"},
        // ENV - Environnement (id=7)
        {"Arbre tombé sur la chaussée", "Nid de guêpes à détruire", "Pollution de cours d'eau", "Dégâts dus à la tempête"}
    };

    // Adresses dans Lyon
    private static final String[] ADRESSES = {
        "Place Bellecour, Lyon 2ème",
        "Rue de la République, Lyon 1er",
        "Boulevard des Belges, Lyon 6ème",
        "Avenue Jean Jaurès, Lyon 7ème",
        "Rue Paul Bert, Lyon 3ème",
        "Place des Terreaux, Lyon 1er",
        "Quai du Rhône, Lyon 2ème",
        "Rue Garibaldi, Lyon 3ème",
        "Avenue Berthelot, Lyon 7ème",
        "Rue de la Part-Dieu, Lyon 3ème",
        "Place Carnot, Lyon 2ème",
        "Rue Victor Hugo, Lyon 2ème",
        "Boulevard de la Croix-Rousse, Lyon 4ème",
        "Avenue des Frères Lumière, Lyon 8ème",
        "Rue de Marseille, Lyon 7ème"
    };

    // Zone de Lyon (latitude/longitude)
    private static final double LAT_MIN = 45.72;
    private static final double LAT_MAX = 45.80;
    private static final double LON_MIN = 4.79;
    private static final double LON_MAX = 4.90;

    private static final String[] STATUTS = {"En attente", "En cours", "Signalé"};

    /**
     * Génère un nouvel incident sous forme de JSON.
     * @return Le JSON de l'incident à envoyer à l'API
     */
    public String generateIncidentJson() {
        incidentCount++;

        // Choisir un type d'incident aléatoire
        int typeIndex = random.nextInt(TYPE_INCIDENT_IDS.length);
        int typeIncidentId = TYPE_INCIDENT_IDS[typeIndex];
        String typeCode = TYPE_CODES[typeIndex];

        // Choisir une description correspondant au type
        String[] descriptionsForType = DESCRIPTIONS[typeIndex];
        String description = descriptionsForType[random.nextInt(descriptionsForType.length)];

        // Choisir une adresse aléatoire
        String adresse = ADRESSES[random.nextInt(ADRESSES.length)];

        // Générer des coordonnées aléatoires dans Lyon
        double latitude = LAT_MIN + (LAT_MAX - LAT_MIN) * random.nextDouble();
        double longitude = LON_MIN + (LON_MAX - LON_MIN) * random.nextDouble();

        // Heure actuelle
        String heureAppel = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        // Statut (généralement "En attente" pour un nouvel incident)
        String statut = STATUTS[0]; // "En attente"

        // Construire le JSON (Locale.US pour forcer le point décimal)
        String json = String.format(Locale.US,
            "{" +
                "\"description\": \"[%s] %s (Simulation #%d)\"," +
                "\"adresse_sinistre\": \"%s\"," +
                "\"heure_appel\": \"%s\"," +
                "\"id_type_incident\": %d," +
                "\"statut\": \"%s\"," +
                "\"latitude\": %.6f," +
                "\"longitude\": %.6f" +
            "}",
            typeCode,
            description,
            incidentCount,
            adresse,
            heureAppel,
            typeIncidentId,
            statut,
            latitude,
            longitude
        );

        System.out.println("🆕 Génération incident #" + incidentCount + " - Type: " + typeCode + " - " + description);
        
        return json;
    }

    /**
     * Retourne l'endpoint pour créer un incident.
     * @return Le chemin de l'API pour les incidents
     */
    public String getIncidentEndpoint() {
        return "/api/incidents";
    }

    /**
     * Retourne le nombre d'incidents générés.
     * @return Nombre d'incidents
     */
    public int getIncidentCount() {
        return incidentCount;
    }
}
