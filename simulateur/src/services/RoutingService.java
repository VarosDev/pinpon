package services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import models.Route;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoutingService {
    private final HttpClient client;
    private final ObjectMapper mapper;

    public RoutingService() {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.mapper = new ObjectMapper();
    }

    public Route getRoute(double startLat, double startLon, double endLat, double endLon) {
        // OSRM expects: lon,lat;lon,lat
        // Utilisation de Locale.US pour avoir des points au lieu de virgules
        String url = String.format(Locale.US,
                "http://router.project-osrm.org/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
                startLon, startLat, endLon, endLat);

        System.out.println("🗺️ OSRM Request: " + url);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode root = mapper.readTree(response.body());
                JsonNode routes = root.get("routes");
                if (routes.isArray() && routes.size() > 0) {
                    JsonNode geometry = routes.get(0).get("geometry");
                    JsonNode coords = geometry.get("coordinates");

                    List<double[]> path = new ArrayList<>();
                    if (coords.isArray()) {
                        for (JsonNode coord : coords) {
                            double lon = coord.get(0).asDouble();
                            double lat = coord.get(1).asDouble();
                            path.add(new double[] { lat, lon });
                        }
                    }
                    System.out.println("✅ Route trouvée (" + path.size() + " points)");
                    return new Route(path);
                } else {
                    System.err.println("⚠️ Aucune route trouvée dans la réponse JSON.");
                }
            } else {
                System.err.println("❌ OSRM Error: " + response.statusCode());
            }
        } catch (Exception e) {
            System.err.println("❌ Exception Routing: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }
}
