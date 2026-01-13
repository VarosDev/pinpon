package modules;

import services.LocationService;
import generators.EventGenerator;
import http.ApiClient;

import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IncidentSimulator {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    // Permet de planifier les incidents
    private final LocationService locationService = new LocationService();
    // Permet de générer des localisations réalistes
    private final EventGenerator eventGenerator;
    // Permet de générer des incidents
    private final Random random = new Random();

    // keycloak & client
    private final ApiClient apiClient;

    private static final int MAX_INCIDENTS = 5;
    private final int intervalMs;

    public IncidentSimulator(int intervalMs) {
        this.intervalMs = intervalMs;
        System.out.println("🔧 Configuration IncidentSimulator...");

        // Initialisation du service de localisation (async)
        new Thread(() -> {
            this.locationService.initialize();
        }).start();
        /*
         * Lance une nouvelle tâche en parallèle, dans un nouveau thread, pour exécuter
         * this.locationService.initialize(); sans bloquer le thread principal.
         * Pendant ce temps :
         * - le programme continue son exécution
         * - le constructeur IncidentSimulator ne bloque pas
         */
        // Initialisation du générateur
        this.eventGenerator = new EventGenerator(this.locationService);

        // Récupération des ENV
        String kcUrl = System.getenv("KEYCLOAK_URL");
        String kcRealm = System.getenv("KEYCLOAK_REALM");
        String kcClientId = System.getenv("KEYCLOAK_CLIENT_ID");
        String kcUser = System.getenv("KEYCLOAK_USER_JAVA");
        String kcPass = System.getenv("KEYCLOAK_PASSWORD_JAVA");
        String kcSecret = System.getenv("KEYCLOAK_CLIENT_SECRET");

        String apiUrl = "http://localhost:8000";

        System.out.println("  Auth Config: " + kcUrl + " / " + kcRealm + " / " + kcUser);
        System.out.println("  API URL: " + apiUrl);

        // Création du client API
        this.apiClient = new ApiClient(
                apiUrl,
                kcUrl,
                kcRealm,
                kcUser,
                kcPass,
                kcClientId,
                kcSecret);
    }

    public void start() {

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
                    return;
                }
                /*
                 * En Java, la méthode Thread.sleep() sert à suspendre l’exécution d’un thread
                 * pendant un certain temps. Cependant, pendant ce sommeil, le thread peut
                 * recevoir un signal d’interruption (par exemple via thread.interrupt()),
                 * indiquant qu’il doit cesser son attente, thread.interrupt() pose un drapeau
                 * interne sur le thread (interrupted flag = true).. Si le thread est interrompu
                 * pendant
                 * les méthodes Thread.sleep(), etc... , il lance l’exception
                 * InterruptedException et
                 * réinitialise le drapeau.
                 * 
                 * C’est-à-dire que, techniquement, le thread n’est plus marqué comme
                 * “interrompu”. Les autres morceaux de code qui voudraient vérifier si
                 * le thread a été interrompu (Thread.currentThread().isInterrupted())
                 * ne sauraient rien.
                 * 
                 * Après avoir attrapé l’exception, on remet le drapeau d’interruption
                 * (Thread.currentThread().interrupt();) pour que le thread reste marqué comme
                 * interrompu.
                 * Ainsi tout le monde est capable de savoir que ce thread est arrêté.
                 * 
                 * Comme il s’agit d’une exception vérifiée, Java oblige à la gérer
                 * explicitement.
                 * C’est pourquoi on place toujours Thread.sleep() dans un bloc try/catch :
                 * pour pouvoir traiter correctement l’interruption, restaurer le signal
                 * si nécessaire et arrêter ou adapter le comportement du thread de manière
                 * sûre.
                 */
                retries--;
            }
        }
        if (retries == 0) {
            System.err.println("L'API n'a jamais démarré !");
            System.exit(1);
        }

        System.out.println("[INCIDENT] Démarrage du simulateur d'incidents (Max: " + MAX_INCIDENTS + ")...");
        // Premier tir immédiat
        scheduler.schedule(this::generateIncident, 1000, TimeUnit.MILLISECONDS);
    }

    private void generateIncident() {
        if (eventGenerator.getIncidentCount() >= MAX_INCIDENTS) {
            System.out.println("✅ Max incidents atteints. Fin de la simulation d'incidents.");
            return;
        }

        try { // Génération et envoi d'un incident
              // 1. Génération JSON
            String jsonPayload = eventGenerator.generateIncidentJson();

            // 2. Envoi API (ApiClient gère l'auth et le retry)
            String endpoint = eventGenerator.getIncidentEndpoint();
            try {
                String response = apiClient.post(endpoint, jsonPayload);
                System.out.println("-> Envoyé avec succès. Réponse: " + response);
            } catch (Exception e) {
                System.err.println("Erreur lors de l'appel POST: " + e.getMessage());
            }

        } catch (Exception e) { // Erreur générale
            System.err.println("❌ Erreur IncidentSimulator: " + e.getMessage());
        } finally { // Dans tous les cas, on planifie le suivant
            scheduleNext();
        }
    }

    private void scheduleNext() {
        if (eventGenerator.getIncidentCount() < MAX_INCIDENTS) {
            // Délai aléatoire entre 2 et 5 minutes
            int minDelay = 120000;
            int maxDelay = 60000 * 5;
            int delay = random.nextInt(maxDelay - minDelay + 1) + minDelay;
            System.out.println("⏳ Prochain incident dans " + (delay / 1000) + "s ...");
            scheduler.schedule(this::generateIncident, delay, TimeUnit.MILLISECONDS);
        }
    }
}
