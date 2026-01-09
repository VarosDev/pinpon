package services;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.Locale;

/**
 * Service de génération de coordonnées réalistes pour les incidents.
 * Utilise l'API Overpass d'OpenStreetMap pour récupérer des emplacements réels
 * correspondant à chaque type d'incident.
 */
public class LocationService {
    private final HttpClient client;
    private final Random random = new Random();

    // Zone de Lyon (bounding box)
    private static final double LAT_MIN = 45.72;
    private static final double LAT_MAX = 45.80;
    private static final double LON_MIN = 4.79;
    private static final double LON_MAX = 4.90;

    // Stockage des coordonnées par type d'incident
    private final Map<Integer, List<Location>> locationsByType = new HashMap<>();

    // API Overpass et Nominatim
    private static final String OVERPASS_API = "https://overpass-api.de/api/interpreter";
    private static final String NOMINATIM_API = "https://nominatim.openstreetmap.org/reverse";

    /**
     * Classe interne pour stocker une localisation (latitude, longitude, adresse)
     */
    public static class Location {
        public final double latitude;
        public final double longitude;
        public final String address;

        public Location(double latitude, double longitude, String address) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.address = address;
        }
    }

    public LocationService() {
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Initialise le service en chargeant les coordonnées pour tous les types
     * d'incidents.
     */
    public void initialize() {
        System.out.println("📍 Initialisation du service de localisation...");

        // SAP (1) - Secours à personnes : bâtiments résidentiels et commerciaux
        loadLocations(1, buildQueryForBuildings());

        // AVP (2) - Accidents : intersections et routes principales
        loadLocations(2, buildQueryForRoads());

        // INC (3) - Incendies : tous types de bâtiments
        loadLocations(3, buildQueryForBuildings());

        // TECH (4) - Risques technologiques : zones industrielles
        loadLocations(4, buildQueryForIndustrial());

        // SAUV (5) - Sauvetages : bâtiments + cours d'eau
        loadLocations(5, buildQueryForRescue());

        // INFRA (6) - Infrastructures : bâtiments et équipements publics
        loadLocations(6, buildQueryForInfrastructure());

        // ENV (7) - Environnement : parcs et espaces verts
        loadLocations(7, buildQueryForEnvironment());

        System.out.println("✅ Service de localisation initialisé avec succès !");
    }

    /**
     * Récupère une localisation aléatoire pour un type d'incident donné.
     * 
     * @param typeIncidentId L'ID du type d'incident (1-7)
     * @return Une localisation aléatoire correspondant au type
     */
    public Location getRandomLocation(int typeIncidentId) {
        List<Location> locations = locationsByType.get(typeIncidentId);

        if (locations == null || locations.isEmpty()) {
            System.err.println(
                    "⚠️ Aucune localisation disponible pour le type " + typeIncidentId + ", génération aléatoire...");
            return generateRandomLocation();
        }

        return locations.get(random.nextInt(locations.size()));
    }

    /**
     * Charge les localisations depuis l'API Overpass pour un type d'incident.
     */
    private void loadLocations(int typeId, String overpassQuery) {
        try {
            System.out.println("  📥 Chargement des localisations pour le type " + typeId + "...");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(OVERPASS_API))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers
                            .ofString("data=" + URLEncoder.encode(overpassQuery, StandardCharsets.UTF_8)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                List<Location> locations = parseOverpassResponse(response.body());
                locationsByType.put(typeId, locations);
                System.out.println("  ✅ " + locations.size() + " localisations chargées pour le type " + typeId);
            } else {
                System.err.println(
                        "  ⚠️ Erreur API Overpass (code " + response.statusCode() + ") pour le type " + typeId);
                locationsByType.put(typeId, generateFallbackLocations());
            }

            // Pause entre les requêtes pour respecter les limites de l'API
            Thread.sleep(1000);

        } catch (Exception e) {
            System.err.println(
                    "  ⚠️ Erreur lors du chargement des localisations pour le type " + typeId + ": " + e.getMessage());
            locationsByType.put(typeId, generateFallbackLocations());
        }
    }

    /**
     * Parse la réponse JSON de l'API Overpass pour extraire les coordonnées.
     */
    private List<Location> parseOverpassResponse(String json) {
        List<Location> locations = new ArrayList<>();

        try {
            // Parsing simple du JSON (sans bibliothèque externe)
            int elementsStart = json.indexOf("\"elements\":[");
            if (elementsStart == -1)
                return locations;

            String elementsSection = json.substring(elementsStart);
            String[] parts = elementsSection.split("\\{");

            int count = 0;
            int maxLocations = 20; // Limite de 20 localisations par type pour réduire le temps d'initialisation

            for (String part : parts) {
                if (part.contains("\"lat\":") && part.contains("\"lon\":") && count < maxLocations) {
                    try {
                        double lat = extractNumber(part, "\"lat\":");
                        double lon = extractNumber(part, "\"lon\":");

                        // TOUJOURS utiliser Nominatim pour garantir la correspondance
                        // adresse/coordonnées
                        String address = getRealAddressFromNominatim(lat, lon);

                        // Ne garder que si on a réussi à obtenir une vraie adresse
                        if (address != null && !address.equals("Lyon")) {
                            locations.add(new Location(lat, lon, address));
                            count++;
                        }

                        // Petite pause pour respecter les limites de Nominatim (1 req/sec)
                        Thread.sleep(1100);
                    } catch (Exception e) {
                        // Ignore les éléments invalides
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ Erreur lors du parsing de la réponse Overpass: " + e.getMessage());
        }

        return locations;
    }

    /**
     * Extrait un nombre d'une chaîne JSON.
     */
    private double extractNumber(String json, String key) {
        int start = json.indexOf(key);
        if (start == -1)
            throw new IllegalArgumentException("Clé non trouvée");

        start += key.length();
        int end = json.indexOf(",", start);
        if (end == -1)
            end = json.indexOf("}", start);

        String numberStr = json.substring(start, end).trim();
        return Double.parseDouble(numberStr);
    }

    /**
     * Récupère une adresse réelle via l'API Nominatim (géocodage inverse).
     */
    private String getRealAddressFromNominatim(double lat, double lon) {
        try {
            String url = String.format(Locale.US,
                    "%s?lat=%.6f&lon=%.6f&format=json&addressdetails=1",
                    NOMINATIM_API, lat, lon);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "PinponSimulator/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseNominatimAddress(response.body());
            } else {
                System.err.println("⚠️ Nominatim HTTP " + response.statusCode() + " pour " + lat + "," + lon);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Erreur Nominatim pour " + lat + "," + lon + ": " + e.getMessage());
        }

        // En cas d'erreur, retourner "Lyon" pour ignorer cette localisation
        return "Lyon";
    }

    /**
     * Parse la réponse JSON de Nominatim pour extraire l'adresse.
     */
    private String parseNominatimAddress(String json) {
        try {
            // Extraction des composants d'adresse
            String housenumber = extractJsonString(json, "\"house_number\":\"");
            String road = extractJsonString(json, "\"road\":\"");
            String suburb = extractJsonString(json, "\"suburb\":\"");
            String quarter = extractJsonString(json, "\"quarter\":\"");
            String city_district = extractJsonString(json, "\"city_district\":\"");

            // Construction de l'adresse
            StringBuilder address = new StringBuilder();

            if (housenumber != null && !housenumber.isEmpty()) {
                address.append(housenumber).append(" ");
            }

            if (road != null && !road.isEmpty()) {
                address.append(road);
            } else if (suburb != null && !suburb.isEmpty()) {
                address.append(suburb);
            } else if (quarter != null && !quarter.isEmpty()) {
                address.append(quarter);
            }

            if (city_district != null && !city_district.isEmpty()) {
                if (address.length() > 0)
                    address.append(", ");
                address.append(city_district);
            }

            return address.length() > 0 ? address.toString() : "Lyon";

        } catch (Exception e) {
            return "Lyon";
        }
    }

    /**
     * Extrait une chaîne de caractères d'un JSON simple.
     */
    private String extractJsonString(String json, String key) {
        int start = json.indexOf(key);
        if (start == -1)
            return null;

        start += key.length();
        int end = json.indexOf("\"", start);
        if (end == -1)
            return null;

        return json.substring(start, end);
    }

    /**
     * Génère une localisation aléatoire de secours AVEC adresse réelle via
     * Nominatim.
     */
    private Location generateRandomLocation() {
        double lat = LAT_MIN + (LAT_MAX - LAT_MIN) * random.nextDouble();
        double lon = LON_MIN + (LON_MAX - LON_MIN) * random.nextDouble();

        // Utiliser Nominatim pour obtenir la vraie adresse
        String address = getRealAddressFromNominatim(lat, lon);

        // Si échec, réessayer avec de nouvelles coordonnées
        int attempts = 0;
        while ((address == null || address.equals("Lyon")) && attempts < 3) {
            lat = LAT_MIN + (LAT_MAX - LAT_MIN) * random.nextDouble();
            lon = LON_MIN + (LON_MAX - LON_MIN) * random.nextDouble();
            address = getRealAddressFromNominatim(lat, lon);
            attempts++;
            try {
                Thread.sleep(1100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return new Location(lat, lon, address);
    }

    /**
     * Génère des localisations de secours si l'API Overpass échoue.
     */
    private List<Location> generateFallbackLocations() {
        System.out.println("  ⚠️ Génération de localisations de secours (Mode rapide)...");
        List<Location> fallback = new ArrayList<>();
        // On réduit à 2 pour ne pas bloquer le démarrage pendant 2 minutes si l'API est
        // down
        // On réduit à 2 pour ne pas bloquer le démarrage pendant 2 minutes si l'API est
        // down
        for (int i = 0; i < 2; i++) {
            fallback.add(generateRandomLocation());
        }
        return fallback;
    }

    // ========== Requêtes Overpass pour chaque type d'incident ==========

    /**
     * Requête pour les bâtiments (SAP, INC).
     */
    private String buildQueryForBuildings() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"building\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"building\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }

    /**
     * Requête pour les routes et intersections (AVP).
     */
    private String buildQueryForRoads() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"highway\"~\"crossing|traffic_signals\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"highway\"~\"primary|secondary|tertiary|residential\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }

    /**
     * Requête pour les zones industrielles (TECH).
     */
    private String buildQueryForIndustrial() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"landuse\"=\"industrial\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"landuse\"=\"industrial\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  node[\"building\"=\"industrial\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"building\"=\"industrial\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }

    /**
     * Requête pour les sauvetages (SAUV) - bâtiments + cours d'eau.
     */
    private String buildQueryForRescue() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"building\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"building\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"waterway\"=\"river\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }

    /**
     * Requête pour les infrastructures (INFRA).
     */
    private String buildQueryForInfrastructure() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"amenity\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"amenity\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  node[\"building\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }

    /**
     * Requête pour l'environnement (ENV) - parcs et espaces verts.
     */
    private String buildQueryForEnvironment() {
        return String.format(
                "[out:json][timeout:25];" +
                        "(" +
                        "  node[\"leisure\"=\"park\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"leisure\"=\"park\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  node[\"natural\"=\"tree\"](%.2f,%.2f,%.2f,%.2f);" +
                        "  way[\"landuse\"=\"grass\"](%.2f,%.2f,%.2f,%.2f);" +
                        ");" +
                        "out center 30;",
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX,
                LAT_MIN, LON_MIN, LAT_MAX, LON_MAX);
    }
}
