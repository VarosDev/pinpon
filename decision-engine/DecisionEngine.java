import com.rabbitmq.client.*;
import java.nio.charset.StandardCharsets;

public class DecisionEngine {

    private static final String QUEUE_NAME = "interventions";
    private static final String RABBITMQ_HOST = "rabbitmq";
    private static final String USER = "adminrabbit";
    private static final String PASSWORD = "P@ssword!";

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

        System.out.println("DecisionEngine prêt, en attente d'interventions...");

        channel.basicConsume(
            QUEUE_NAME,
            false,
            (consumerTag, delivery) -> {
                String message = new String(
                    delivery.getBody(),
                    StandardCharsets.UTF_8
                );

                try {
                    System.out.println("Intervention reçue : " + message);

                    // 👉 TA LOGIQUE METIER ICI
                    attribuerVehicule(message);

                    channel.basicAck(
                        delivery.getEnvelope().getDeliveryTag(),
                        false
                    );

                } catch (Exception e) {
                    e.printStackTrace();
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
                System.out.println("Connexion à RabbitMQ...");
                return factory.newConnection();
            } catch (Exception e) {
                System.out.println("RabbitMQ indisponible, retry dans 5s");
                Thread.sleep(5000);
            }
        }
    }

    private static void attribuerVehicule(String json) {
        System.out.println("Calcul du meilleur véhicule...");
        // parsing JSON + algo
    }
}
