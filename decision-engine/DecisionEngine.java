import com.rabbitmq.client.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import config.Configuration;
import database.DatabaseQueries;
import models.*;
import algorithm.VehicleAssigner;
import http.FastApiClient;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public class DecisionEngine {

    private static final Logger logger = LoggerFactory.getLogger(DecisionEngine.class);
    private static final String QUEUE_NAME = Configuration.QUEUE_NAME;
    private static final String RABBITMQ_HOST = Configuration.RABBITMQ_HOST;
    private static final String USER = Configuration.RABBITMQ_USER;
    private static final String PASSWORD = Configuration.RABBITMQ_PASSWORD;

    public static void main(String[] args) throws Exception {

        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(RABBITMQ_HOST);
        factory.setUsername(USER);
        factory.setPassword(PASSWORD);

        // Utilisation de connectWithRetry pour gérer la disponibilité de RabbitMQ
        Connection connection = connectWithRetry(factory);
        Channel channel = connection.createChannel();

        channel.queueDeclare(
            QUEUE_NAME,
            true,
            false,
            false,
            null
        );

        // Back-pressure (1 message à la fois)
        channel.basicQos(1);

        logger.info("DecisionEngine ready, waiting for interventions...");

        channel.basicConsume(
            QUEUE_NAME,
            false,
            (consumerTag, delivery) -> {
                String message = new String(
                    delivery.getBody(),
                    StandardCharsets.UTF_8
                );

                try {
                    logger.info("Intervention received: {}", message);

                    // Logique métier d'assignation de véhicules
                    attribuerVehicule(message);

                    // Acknowledge success
                    channel.basicAck(
                        delivery.getEnvelope().getDeliveryTag(),
                        false
                    );

                } catch (Exception e) {
                    logger.error("Error processing message: {}", message, e);
                    // Negative acknowledge with requeue
                    channel.basicNack(
                        delivery.getEnvelope().getDeliveryTag(),
                        false,
                        true
                    );
                }
            },
            consumerTag -> {}
        );
    }

    // ===============================
    // Méthode pour retry si RabbitMQ n’est pas disponible
    // ===============================
    private static Connection connectWithRetry(ConnectionFactory factory) throws InterruptedException {
        while (true) {
            try {
                logger.info("Connecting to RabbitMQ...");
                return factory.newConnection();
            } catch (Exception e) {
                logger.warn("RabbitMQ unavailable, retrying in 5s");
                Thread.sleep(5000);
            }
        }
    }

    /**
     * Logique métier d'assignation de véhicules
     * @param json Message JSON contenant l'id_incident
     */

    // json envoyé par le broker RabbitMQ -> {"id_incident": 213}

    private static void attribuerVehicule(String json) {
        try {
            logger.info("Processing message: {}", json);

            // 1. Parser le JSON
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> data = mapper.readValue(json, Map.class);

            if (!data.containsKey("id_incident")) {
                logger.error("Missing 'id_incident' in message: {}", json);
                throw new IllegalArgumentException("Missing id_incident in message");
            }

            int idIncident = (Integer) data.get("id_incident");
            logger.info("Processing incident ID: {}", idIncident);

            // 2. Récupérer les détails de l'incident depuis la DB
            Incident incident = DatabaseQueries.getIncidentById(idIncident);

            // 3. Valider les coordonnées
            if (incident.latitude() == 0.0 || incident.longitude() == 0.0) {
                logger.error("Incident {} has no coordinates", idIncident);
                throw new IllegalStateException("Incident missing coordinates");
            }

            // 4. Exécuter l'algorithme de décision
            DecisionResult decision = VehicleAssigner.assignVehicles(incident);

            // 5. Envoyer la décision à FastAPI
            FastApiClient.createIntervention(decision);

            logger.info("Successfully processed incident {} - Assigned caserne {} with {} vehicles",
                idIncident, decision.idCaserneChoisie(), decision.idsVehiculesAssignes().size());

        } catch (Exception e) {
            logger.error("Error in attribuerVehicule: {}", json, e);
            throw new RuntimeException(e); // Re-throw to trigger NACK
        }
    }
}
