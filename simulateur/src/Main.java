import core.SimulationEngine;

public class Main {

    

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
        SimulationEngine engine = new SimulationEngine(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);

        
        engine.start();

        // Le thread principal peut attendre ou juste laisser le scheduler tourner (qui
        // n'est pas démon par défaut)
    }
}
