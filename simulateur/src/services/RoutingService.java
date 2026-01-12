package services;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Service de calcul d'itinéraire utilisant l'API OSRM.
 */
public class RoutingService {

    private final HttpClient client;
    private static final String OSRM_API_URL = System.getenv().getOrDefault("OSRM_API_URL",
            "http://router.project-osrm.org");

    public RoutingService() {
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Récupère un itinéraire entre deux points via OSRM.
     * 
     * @return Liste de coordonnées [lat, lon] représentant le chemin, ou null si
     *         échec.
     */
    public List<double[]> getRoute(double startLat, double startLon, double endLat, double endLon) {
        String url = String.format(Locale.US,
                "%s/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                OSRM_API_URL, startLon, startLat, endLon, endLat); // OSRM attend lon,lat

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseOsrmResponse(response.body());
            } else {
                System.err.println("⚠️ Erreur OSRM (HTTP " + response.statusCode() + ")");
            }
        } catch (Exception e) {
            System.err.println("⚠️ Erreur appel OSRM : " + e.getMessage());
        }
        return null;
    }

    /**
     * Parse manuellement la réponse JSON d'OSRM pour extraire les coordonnées.
     * Structure simplifiée : root -> routes[] -> geometry -> coordinates[][]
     */
    private List<double[]> parseOsrmResponse(String json) {
        List<double[]> path = new ArrayList<>();
        try {
            int geomStart = json.indexOf("\"coordinates\":[");
            if (geomStart == -1)
                return null;

            int arrayStart = geomStart + 15; // length of "coordinates":["
            int arrayEnd = findClosingBracket(json, arrayStart);

            if (arrayEnd == -1)
                return null;

            String coordsContent = json.substring(arrayStart, arrayEnd);
            // coordsContent ressemble à [lon,lat],[lon,lat],...

            // Nettoyage basique
            coordsContent = coordsContent.replace("[", "").replace("]", "");
            String[] values = coordsContent.split(",");

            for (int i = 0; i < values.length; i += 2) {
                if (i + 1 < values.length) {
                    double lon = Double.parseDouble(values[i]);
                    double lat = Double.parseDouble(values[i + 1]);
                    path.add(new double[] { lat, lon });
                }
            }
            return path;

        } catch (Exception e) {
            System.err.println("⚠️ Erreur parsing OSRM : " + e.getMessage());
            return null;
        }
    }

    private int findClosingBracket(String text, int start) {
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[')
                depth++;
            else if (c == ']') {
                if (depth == 0)
                    return i;
                depth--;
            }
        }
        return -1;
    }
}
