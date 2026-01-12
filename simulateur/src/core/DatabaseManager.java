package core;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {

    private static DatabaseManager instance;
    private Connection connection;

    private final String url;
    private final String user;
    private final String password;

    private DatabaseManager() {
        // Chargement configuration Env
        String host = System.getenv().getOrDefault("POSTGRES_HOST", "localhost");
        // String port = System.getenv().getOrDefault("POSTGRES_PORT", "5432");
        String port = "5432";
        String dbName = System.getenv().getOrDefault("POSTGRES_DB", "postgres");

        this.url = "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
        this.user = System.getenv().getOrDefault("POSTGRES_USER", "postgres");
        this.password = System.getenv().getOrDefault("POSTGRES_PASSWORD", "postgres");

        // DEBUG: Afficher les infos de connexion pour diagnostic
        System.out.println("DEBUG DB Config: host=" + host + ", port=" + port + ", db=" + dbName);

        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("❌ Driver PostgreSQL introuvable !");
            e.printStackTrace();
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            System.out.println("🔌 (Re)Connexion DB: " + url + " (User: " + user + ")");
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }
}
