package core;

import generators.EventGenerator;
import http.ApiClient;
import javax.net.ssl.HttpsURLConnection;
import services.LocationService;

import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final LocationService locationService;
    private final ScheduledExecutorService scheduler;
    private final Random random = new Random();
    private volatile boolean running = true;

    // Intervalle de génération d'incidents (en secondes)
    private static final int MIN_INTERVAL_SECONDS = 10;   // 1 minute 60
    private static final int MAX_INTERVAL_SECONDS = 250;  // 10 minutes 600 
    

    // static { // Désactive la vérification des certificats SSL
    //     HttpsURLConnection.setDefaultHostnameVerifier(
    //             (hostname, session) -> true
    //     );
    // }

    public SimulationEngine(String apiUrl, String kcUrl, String kcRealm, String kcUser, String kcPassword,
            String kcClientId, String kcClientSecret) {

        this.apiClient = new ApiClient(apiUrl, kcUrl, kcRealm, kcUser, kcPassword, kcClientId, kcClientSecret);

        // Initialiser le service de localisation
        this.locationService = new LocationService();

        // Créer le générateur d'événements avec le service de localisation
        this.eventGenerator = new EventGenerator(locationService);
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    /**
     * Génère un délai aléatoire entre MIN et MAX secondes.
     */
    private int getRandomDelay() {
        return MIN_INTERVAL_SECONDS + random.nextInt(MAX_INTERVAL_SECONDS - MIN_INTERVAL_SECONDS + 1);
    }

    public void start() {
        System.out.println("Démarrage du moteur de simulation...");
        System.out.println("Intervalle de génération: entre " + MIN_INTERVAL_SECONDS + " et " + MAX_INTERVAL_SECONDS + " secondes");

        System.out.println("Vérification si l'API est prête...");
        int retries = 10;
        while (retries > 0) {
            if (apiClient.healthCheck()) {
                System.out.println("API prête !");
                break;
            } else {
                System.out.println("API pas prête, attente 2s...");
                try {
                    Thread.sleep(2000);
                    System.out.println("Attente de 2sec en cours....");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Thread sleep interrompu");
                }
                /*
                En Java, la méthode Thread.sleep() sert à suspendre l’exécution d’un thread 
                pendant un certain temps. Cependant, pendant ce sommeil, le thread peut 
                recevoir un signal d’interruption (par exemple via thread.interrupt()), 
                indiquant qu’il doit cesser son attente, thread.interrupt() pose un drapeau 
                interne sur le thread (interrupted flag = true).. Si le thread est interrompu pendant 
                les méthodes Thread.sleep(), etc... , il lance l’exception InterruptedException et 
                réinitialise le drapeau. 

                C’est-à-dire que, techniquement, le thread n’est plus marqué comme 
                “interrompu”. Les autres morceaux de code qui voudraient vérifier si 
                le thread a été interrompu (Thread.currentThread().isInterrupted()) 
                ne sauraient rien.

                Après avoir attrapé l’exception, on remet le drapeau d’interruption 
                (Thread.currentThread().interrupt();) pour que le thread reste marqué comme interrompu.
                Ainsi tout le monde est capable de savoir que ce thread est arrêté.
                
                Comme il s’agit d’une exception vérifiée, Java oblige à la gérer explicitement. 
                C’est pourquoi on place toujours Thread.sleep() dans un bloc try/catch : 
                pour pouvoir traiter correctement l’interruption, restaurer le signal 
                si nécessaire et arrêter ou adapter le comportement du thread de manière sûre.
                 */
                retries--;
            }
        }
        if (retries == 0) {
            System.err.println("L'API n'a jamais démarré !");
            System.exit(1);
        }

        if (!apiClient.authenticate()) {
            throw new RuntimeException("Échec authentification Keycloak");
        }

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        // Planifier le premier incident
        System.out.println("\nDémarrage de la génération d'incidents...");
        scheduleNextIncident();
    }

    /**
     * Planifie le prochain incident avec un délai aléatoire.
     */
    private void scheduleNextIncident() {
        if (!running) return;

        int delay = getRandomDelay();
        System.out.println("⏱️ Prochain incident dans " + delay + " secondes (" + (delay / 60) + " min " + (delay % 60) + " sec)");

        scheduler.schedule(() -> {
            if (!running) return;

            try {
                String incidentJson = eventGenerator.generateIncidentJson();
                String endpoint = eventGenerator.getIncidentEndpoint();

                String response = apiClient.post(endpoint, incidentJson);

                if (response != null) {
                    System.out.println("Total incidents générés: " + eventGenerator.getIncidentCount());
                }

            } catch (Exception e) {
                System.err.println("Erreur lors de la génération d'incident: " + e.getMessage());
            }

            // Planifier le prochain incident
            scheduleNextIncident();

        }, delay, TimeUnit.SECONDS);
    }

    public void stop() {
        if (running) {
            System.out.println("\nArrêt du moteur de simulation...");
            System.out.println("Nombre total d'incidents générés: " + eventGenerator.getIncidentCount());
            running = false;
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("Simulateur arrêté.");
        }
    }
}
