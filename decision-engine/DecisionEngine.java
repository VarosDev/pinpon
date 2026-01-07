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

    private static final Logger logger =
            LoggerFactory.getLogger(DecisionEngine.class);

    private static final ObjectMapper mapper = new ObjectMapper();

    // ===============================
    // MAIN
    // ===============================
    public static void main(String[] args) throws Exception {

        logger.info("Starting DecisionEngine...");

        // Initialisation FastAPI / Keycloak
        if (!FastApiClient.authenticate()) {
            throw new RuntimeException("Unable to authenticate to Keycloak");
        }

        ConnectionFactory factory = buildRabbitFactory();
        Connection connection = connectWithRetry(factory);
        Channel channel = connection.createChannel();

        channel.queueDeclare(
                Configuration.QUEUE_NAME,
                true,
                false,
                false,
                null
        );

        channel.basicQos(1);

        logger.info("DecisionEngine ready. Waiting for messages...");

        channel.basicConsume(
                Configuration.QUEUE_NAME,
                false,
                (consumerTag, delivery) ->
                        handleMessage(channel, delivery),
                consumerTag -> {}
        );
    }

    // ===============================
    // MESSAGE HANDLER
    // ===============================
    private static void handleMessage(Channel channel, Delivery delivery) {

        String message = new String(
                delivery.getBody(),
                StandardCharsets.UTF_8
        );

        try {
            logger.info("Message received: {}", message);

            processIncident(message);

            channel.basicAck(
                    delivery.getEnvelope().getDeliveryTag(),
                    false
            );

        } catch (Exception e) {
            logger.error("Message processing failed: {}", message, e);

            try {
                channel.basicNack(
                        delivery.getEnvelope().getDeliveryTag(),
                        false,
                        true // requeue
                );
            } catch (Exception nackError) {
                logger.error("Failed to NACK message", nackError);
            }
        }
    }

    // ===============================
    // BUSINESS LOGIC
    // ===============================
    private static void processIncident(String json) throws Exception {

        Map<String, Object> data = mapper.readValue(json, Map.class);

        Object rawId = data.get("id_incident");
        if (rawId == null) {
            throw new IllegalArgumentException("Missing id_incident");
        }

        int idIncident = Integer.parseInt(rawId.toString());

        logger.info("Processing incident {}", idIncident);

        Incident incident =
                DatabaseQueries.getIncidentById(idIncident);

        if (incident.latitude() == 0.0 || incident.longitude() == 0.0) {
            throw new IllegalStateException(
                    "Incident " + idIncident + " has no coordinates"
            );
        }

        DecisionResult decision =
                VehicleAssigner.assignVehicles(incident);

        logger.info(
                "Decision: caserne={}, vehicles={}, score={}, distance={}km",
                decision.idCaserneChoisie(),
                decision.idsVehiculesAssignes(),
                decision.score(),
                decision.distance()
        );

        FastApiClient.createIntervention(decision);

        logger.info("Incident {} successfully processed", idIncident);
    }

    // ===============================
    // RABBITMQ SETUP
    // ===============================
    private static ConnectionFactory buildRabbitFactory() {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(Configuration.RABBITMQ_HOST);
        factory.setUsername(Configuration.RABBITMQ_USER);
        factory.setPassword(Configuration.RABBITMQ_PASSWORD);
        return factory;
    }

    private static Connection connectWithRetry(
            ConnectionFactory factory
    ) throws InterruptedException {

        while (true) {
            try {
                logger.info("Connecting to RabbitMQ...");
                return factory.newConnection();
            } catch (Exception e) {
                logger.warn("RabbitMQ unavailable, retrying in 5s...");
                Thread.sleep(5000);
            }
        }
    }
}
