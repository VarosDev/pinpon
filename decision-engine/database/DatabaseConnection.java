package database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import config.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnection.class);
    private static HikariDataSource dataSource;

    static {
        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(Configuration.DB_URL);
            config.setUsername(Configuration.DB_USER);
            config.setPassword(Configuration.DB_PASSWORD);
            config.setMaximumPoolSize(Configuration.DB_POOL_SIZE);
            config.setConnectionTimeout(Configuration.DB_CONNECTION_TIMEOUT_MS);
            config.setPoolName("DecisionEnginePool");

            dataSource = new HikariDataSource(config);
            logger.info("Database connection pool initialized: {}", Configuration.DB_URL);
        } catch (Exception e) {
            logger.error("Failed to initialize database connection pool", e);
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("Database connection pool closed");
        }
    }
}
