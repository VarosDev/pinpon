package config;

public class Configuration {

    // =========================
    // RabbitMQ
    // =========================
    public static final String RABBITMQ_HOST = getEnv("RABBITMQ_HOST", "rabbitmq");
    public static final String RABBITMQ_USER = getEnv("RABBITMQ_USER", "adminrabbit");
    public static final String RABBITMQ_PASSWORD = getEnv("RABBITMQ_PASSWORD", "P@ssword!");
    public static final String QUEUE_NAME = "interventions";

    // =========================
    // PostgreSQL
    // =========================
    public static final String DB_URL = String.format(
        "jdbc:postgresql://%s:%s/%s",
        getEnv("POSTGRES_HOST", "postgres"),
        getEnv("POSTGRES_PORT", "5432"),
        getEnv("POSTGRES_DB", "postgres")
    );
    public static final String DB_USER = getEnv("POSTGRES_USER", "postgres");
    public static final String DB_PASSWORD = getEnv("POSTGRES_PASSWORD", "password");

    // =========================
    // FastAPI
    // =========================
    public static final String FASTAPI_BASE_URL =
            getEnv("BACKEND_API_URL", "http://fastapi:8000");

    // =========================
    // Keycloak
    // =========================
    public static final String KCURL = getEnv("KEYCLOAK_URL");
    public static final String KCREALM = getEnv("KEYCLOAK_REALM");
    public static final String KCUSER = getEnv("KEYCLOAK_USER_JAVA");
    public static final String KC_PASSWORD = getEnv("KEYCLOAK_PASSWORD_JAVA");
    public static final String KC_CLIENT_ID = getEnv("KEYCLOAK_CLIENT_ID");
    public static final String KC_CLIENT_SECRET = getEnv("KEYCLOAK_CLIENT_SECRET");

    // =========================
    // Connection Pool
    // =========================
    public static final int DB_POOL_SIZE = 5;
    public static final int DB_CONNECTION_TIMEOUT_MS = 10000;

    // =========================
    // Helpers
    // =========================

    // Avec valeur par défaut
    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }

    // Sans valeur par défaut (retourne null si absent)
    private static String getEnv(String key) {
        return getEnv(key, null);
    }
}
