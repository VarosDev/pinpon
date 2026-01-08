import com.rabbitmq.client.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import config.Configuration;
import database.DatabaseQueries;
import models.*;
import algorithm.VehicleAssigner;
import http.FastApiClient;
import queue.PendingIncidentQueue;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DecisionEngine {

    private static final Logger logger =
            LoggerFactory.getLogger(DecisionEngine.class);

    private static final ObjectMapper mapper = new ObjectMapper();

    // File d'attente pour les incidents en attente
    private static final PendingIncidentQueue pendingQueue = new PendingIncidentQueue();

    // Intervalle de réaffectation (en secondes)
    private static final int REASSIGNMENT_INTERVAL_SECONDS = 30;

    // ===============================
    // MAIN
    // ===============================
    public static void main(String[] args) throws Exception {

        logger.info("Starting DecisionEngine...");

        // Initialisation FastAPI / Keycloak
        if (!FastApiClient.authenticate()) {
            throw new RuntimeException("Unable to authenticate to Keycloak");
        }

        // Démarrer le thread de réaffectation automatique
        startReassignmentThread();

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

        // Tenter l'affectation des véhicules
        Optional<DecisionResult> decision =
                VehicleAssigner.assignVehicles(incident);

        if (decision.isPresent()) {
            // Succès - créer l'intervention
            DecisionResult result = decision.get();

            logger.info(
                    "Decision: caserne={}, vehicles={}, score={}, distance={}km, multi_caserne={}",
                    result.idCaserneChoisie(),
                    result.idsVehiculesAssignes(),
                    result.score(),
                    result.distance(),
                    result.isMultiCaserne()
            );

            FastApiClient.createIntervention(result);

            logger.info("✓ Incident {} successfully processed", idIncident);
        } else {
            // Aucun véhicule disponible - mettre en file d'attente
            pendingQueue.add(incident);

            logger.warn("⏳ Incident {} added to pending queue (no vehicles available). {}",
                    idIncident,
                    pendingQueue.getStats()
            );
        }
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

    // ===============================
    // REASSIGNMENT THREAD
    // ===============================

    /**
     * Démarre un thread qui réessaie périodiquement d'affecter les incidents en attente
     */
    private static void startReassignmentThread() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

        scheduler.scheduleWithFixedDelay(
                () -> {
                    try {
                        processePendingIncidents();
                    } catch (Exception e) {
                        logger.error("Error in reassignment thread", e);
                    }
                },
                REASSIGNMENT_INTERVAL_SECONDS,  // Délai initial
                REASSIGNMENT_INTERVAL_SECONDS,  // Intervalle
                TimeUnit.SECONDS
        );

        logger.info("✓ Reassignment thread started (interval: {}s)", REASSIGNMENT_INTERVAL_SECONDS);
    }

    /**
     * Réessaie d'affecter tous les incidents en attente
     */
    private static void processePendingIncidents() {
        if (pendingQueue.isEmpty()) {
            return;
        }

        logger.info("⏰ Reassignment check: {}", pendingQueue.getStats());

        // Récupérer tous les incidents en attente (triés par priorité)
        var pendingIncidents = pendingQueue.getAllPending();

        int processedCount = 0;
        int successCount = 0;

        for (PendingIncident pending : pendingIncidents) {
            try {
                Incident incident = pending.incident();

                logger.debug("Retrying incident {} (retry #{}, priority: {})",
                        incident.idIncident(),
                        pending.retryCount(),
                        incident.niveauUrgence()
                );

                // Réessayer l'affectation
                Optional<DecisionResult> decision =
                        VehicleAssigner.assignVehicles(incident);

                if (decision.isPresent()) {
                    // Succès - retirer de la file et créer l'intervention
                    pendingQueue.remove(incident.idIncident());
                    DecisionResult result = decision.get();

                    logger.info(
                            "✓ Pending incident {} successfully reassigned: caserne={}, vehicles={}, multi_caserne={}",
                            incident.idIncident(),
                            result.idCaserneChoisie(),
                            result.idsVehiculesAssignes(),
                            result.isMultiCaserne()
                    );

                    FastApiClient.createIntervention(result);

                    successCount++;
                } else {
                    // Toujours pas de véhicules - reste en file
                    logger.debug("✗ Still no vehicles for incident {}", incident.idIncident());
                }

                processedCount++;

            } catch (Exception e) {
                logger.error("Error processing pending incident {}",
                        pending.incident().idIncident(), e);
            }
        }

        if (successCount > 0) {
            logger.info("✓ Reassignment complete: {}/{} incidents processed successfully. {}",
                    successCount,
                    processedCount,
                    pendingQueue.getStats()
            );
        } else if (processedCount > 0) {
            logger.info("⏳ Reassignment complete: 0/{} incidents processed (still waiting). {}",
                    processedCount,
                    pendingQueue.getStats()
            );
        }
    }
}
