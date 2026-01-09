import modules.IncidentSimulator;
import modules.VehicleManager;

public class Main {

    public static void main(String[] args) {
        System.out.println("🚒 Simulateur Modulaire V2 démarré...");

        // 1. Démarrer le gestionnaire de véhicules (Module 1)
        VehicleManager vehicleManager = new VehicleManager();
        vehicleManager.start();

        // 2. Démarrer le simulateur d'incidents (Module 2)
        // Configuration de l'intervalle (défaut 5000ms comme demandé)
        int incidentInterval = 5000;
        try {
            String intervalEnv = System.getenv("INCIDENT_INTERVAL");
            if (intervalEnv != null) {
                incidentInterval = Integer.parseInt(intervalEnv);
            }
        } catch (NumberFormatException e) {
            System.err.println("⚠️ INCIDENT_INTERVAL invalide, utilisation de la valeur par défaut: 5000ms");
        }

        IncidentSimulator incidentSimulator = new IncidentSimulator(incidentInterval);
        incidentSimulator.start();

        // Empêcher la fin du programme
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
