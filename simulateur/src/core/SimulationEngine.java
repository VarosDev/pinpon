package core;

import generators.EventGenerator;
import http.ApiClient;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SimulationEngine {
    private final ApiClient apiClient;
    private final EventGenerator eventGenerator;
    private final ScheduledExecutorService scheduler;
    private volatile boolean running = true;

    public SimulationEngine(String apiUrl) {
        this.apiClient = new ApiClient(apiUrl);
        this.eventGenerator = new EventGenerator();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void start() {
        System.out.println("🚀 Démarrage du moteur de simulation...");

        // Hook d'arrêt
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        // Tâche périodique
        scheduler.scheduleAtFixedRate(() -> {
            if (!running)
                return;

            String endpoint = eventGenerator.getNextTargetEndpoint();
            apiClient.sendGet(endpoint);

        }, 0, 3, TimeUnit.SECONDS);
    }

    public void stop() {
        if (running) {
            System.out.println("\n🛑 Arrêt du moteur...");
            running = false;
            scheduler.shutdown();
        }
    }
}
