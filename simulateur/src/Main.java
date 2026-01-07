// import core.SimulationEngine;
import http.ApiClient;
import javax.net.ssl.HttpsURLConnection;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

public class Main {

    static { // Désactive la vérification des certificats SSL
        HttpsURLConnection.setDefaultHostnameVerifier(
                (hostname, session) -> true
        );
    }

    public static void main(String[] args) throws Exception {
        System.out.println("🚒 Simulateur (Refactored) démarré...");

        String apiUrl = System.getenv("BACKEND_API_URL");
        if (apiUrl == null || apiUrl.isBlank()) {
            System.out.println("⚠️ Variable BACKEND_API_URL non définie, utilisation de localhost par défaut.");
            apiUrl = "http://localhost:8000";
        } else {
            apiUrl = apiUrl.trim();
        }

        // Configuration Keycloak
        String kcUrl = System.getenv("KEYCLOAK_URL");
        if (kcUrl == null || kcUrl.isBlank())
            kcUrl = "https://51.91.76.231/";
        System.out.println("Using Keycloak URL: " + kcUrl);

        String kcRealm = System.getenv("KEYCLOAK_REALM");
        if (kcRealm == null || kcRealm.isBlank())
            kcRealm = "pinpon";
        System.out.println("Using Keycloak Realm: " + kcRealm);

        String kcUser = System.getenv("KEYCLOAK_USER_JAVA");
        if (kcUser == null || kcUser.isBlank())
            kcUser = "test"; // Défaut pour dev
        System.out.println("Using Keycloak User: " + kcUser);

        String kcPassword = System.getenv("KEYCLOAK_PASSWORD_JAVA");
        if (kcPassword == null || kcPassword.isBlank())
            kcPassword = "test"; // Défaut pour dev
        // System.out.println("Using Keycloak Password: " + kcPassword);

        String kcClientId = System.getenv("KEYCLOAK_CLIENT_ID");
        if (kcClientId == null || kcClientId.isBlank())
            kcClientId = "pinpon_frontend";
        System.out.println("Using Keycloak Client ID: " + kcClientId);

        String kcClientSecret = System.getenv("KEYCLOAK_CLIENT_SECRET");
        if (kcClientSecret == null)
            kcClientSecret = "";
        // System.out.println("Using Keycloak Client Secret: " + kcClientSecret);
        // SimulationEngine engine = new SimulationEngine(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);

        ApiClient api = new ApiClient(
                apiUrl,
                kcUrl,
                kcRealm,
                kcUser,
                kcPassword,
                kcClientId,
                kcClientSecret
        );

        System.out.println("Vérification si l'API est prête...");
        int retries = 10;
        while (retries > 0) {
            if (api.healthCheck()) {
                System.out.println("API prête !");
                break;
            } else {
                System.out.println("API pas prête, attente 2s...");
                Thread.sleep(2000);
                retries--;
            }
        }
        if (retries == 0) {
            System.err.println("L'API n'a jamais démarré !");
            System.exit(1);
        }


        if (!api.authenticate()) {
            throw new RuntimeException("Échec authentification Keycloak");
        }


        ObjectMapper mapper = new ObjectMapper();

        List<Map<String, Object>> data = List.of(
                Map.of(
                    "id_vehicule", 2,
                    "latitude", 48.8566,
                    "longitude", 2.3522
                )
        );

        String jsonBody = mapper.writeValueAsString(data);

        System.out.println(jsonBody);
        

        try {
            String result = api.post("/api/vehicules/import", jsonBody);
            System.out.println("Réponse API:");
            System.out.println(result);
        } catch (Exception e) {
            e.printStackTrace();
        }

        
        // engine.start();

        // Le thread principal peut attendre ou juste laisser le scheduler tourner (qui
        // n'est pas démon par défaut)
    }
}
