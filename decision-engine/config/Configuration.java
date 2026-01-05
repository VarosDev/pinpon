package config;

public class Configuration {
    // RabbitMQ
    public static final String RABBITMQ_HOST = getEnv("RABBITMQ_HOST", "rabbitmq");
    public static final String RABBITMQ_USER = getEnv("RABBITMQ_USER", "adminrabbit");
    public static final String RABBITMQ_PASSWORD = getEnv("RABBITMQ_PASSWORD", "P@ssword!");
    public static final String QUEUE_NAME = "interventions";

    // PostgreSQL
    public static final String DB_URL = String.format(
        "jdbc:postgresql://%s:%s/%s",
        getEnv("POSTGRES_HOST", "postgres"),
        getEnv("POSTGRES_PORT", "5432"),
        getEnv("POSTGRES_DB", "postgres")
    );
    public static final String DB_USER = getEnv("POSTGRES_USER", "postgres");
    public static final String DB_PASSWORD = getEnv("POSTGRES_PASSWORD", "password");

    // FastAPI
    public static final String FASTAPI_BASE_URL = getEnv("BACKEND_API_URL", "http://fastapi:8000");

    // Connection Pool
    public static final int DB_POOL_SIZE = 5;
    public static final int DB_CONNECTION_TIMEOUT_MS = 10000;

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }
}
