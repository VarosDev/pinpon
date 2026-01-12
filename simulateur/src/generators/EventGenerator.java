package generators;

import services.LocationService;
import services.LocationService.Location;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;

/**
 * Générateur d'événements (incidents) pour la simulation.
 * Génère des incidents aléatoires avec des types, descriptions et localisations
 * variées.
 */
public class EventGenerator {

        private final Random random = new Random();
        private final LocationService locationService;
        private int incidentCount = 0;

        /**
         * Constructeur du générateur d'événements.
         * 
         * @param locationService Le service de localisation pour obtenir des
         *                        coordonnées réalistes
         */
        public EventGenerator(LocationService locationService) {
                this.locationService = locationService;
        }

        // Types d'incidents disponibles (correspondant à la table Type_incident)
        private static final int[] TYPE_INCIDENT_IDS = { 1, 2, 3, 4, 5, 6, 7 };
        private static final String[] TYPE_CODES = { "SAP", "AVP", "INC", "TECH", "SAUV", "INFRA", "ENV" };

        // Descriptions d'incidents par type
        private static final String[][] DESCRIPTIONS = {
                        // SAP - Secours à personnes (id=1)
                        { "Personne inconsciente", "Malaise cardiaque", "Chute d'une personne âgée",
                                        "Difficultés respiratoires",
                                        "Personne blessée" },
                        // AVP - Accident (id=2)
                        { "Accident de la route avec blessés", "Collision entre deux véhicules",
                                        "Renversement d'un piéton",
                                        "Accident de moto", "Carambolage sur route" },
                        // INC - Incendies (id=3)
                        { "Feu d'appartement", "Incendie dans un entrepôt", "Feu de véhicule",
                                        "Incendie dans un immeuble",
                                        "Feu de poubelles" },
                        // TECH - Risques technologiques (id=4)
                        { "Fuite de gaz signalée", "Odeur suspecte de produit chimique",
                                        "Déversement de matière dangereuse",
                                        "Incident industriel" },
                        // SAUV - Sauvetages (id=5)
                        { "Personne coincée dans ascenseur", "Animal en danger", "Personne bloquée sur un toit",
                                        "Sauvetage aquatique" },
                        // INFRA - Infrastructures (id=6)
                        { "Effondrement partiel de bâtiment", "Rupture de canalisation", "Câble électrique tombé",
                                        "Inondation de cave" },
                        // ENV - Environnement (id=7)
                        { "Arbre tombé sur la chaussée", "Nid de guêpes à détruire", "Pollution de cours d'eau",
                                        "Dégâts dus à la tempête" }
        };

        private static final String[] STATUTS = { "Nouveau", "En cours", "Terminé" };

        /**
         * Génère un nouvel incident sous forme de JSON.
         * 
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

                // Obtenir une localisation réaliste selon le type d'incident
                Location location = locationService.getRandomLocation(typeIncidentId);
                String adresse = location.address;
                double latitude = location.latitude;
                double longitude = location.longitude;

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
                                longitude);

                System.out.println("🆕 Génération incident #" + incidentCount + " - Type: " + typeCode + " - "
                                + description);

                return json;
        }

        /**
         * Retourne l'endpoint pour créer un incident.
         * 
         * @return Le chemin de l'API pour les incidents
         */
        public String getIncidentEndpoint() {
                return "/api/incidents";
        }

        /**
         * Retourne le nombre d'incidents générés.
         * 
         * @return Nombre d'incidents
         */
        public int getIncidentCount() {
                return incidentCount;
        }
}
