import modules.IncidentSimulator;
import modules.VehicleManager;

public class Main {

    public static void main(String[] args) {
        System.out.println("🚒 Simulateur Modulaire V2 démarré...");

        boolean runVehicles = false;
        boolean runIncidents = false;

        // Analyse des arguments
        if (args.length == 0) {
            // Par défaut, tout lancer
            runVehicles = true;
            runIncidents = true;
        } else {
            for (String arg : args) {
                switch (arg) {
                    case "--vehicles":
                    case "-v":
                        runVehicles = true;
                        break;
                    case "--incidents":
                    case "-i":
                        runIncidents = true;
                        break;
                    default:
                        System.out.println("⚠️ Argument inconnu ignoré: " + arg);
                }
            }
        }

        if (!runVehicles && !runIncidents) {
            System.err.println("❌ Aucun module sélectionné. Utilisez --vehicles (-v) ou --incidents (-i).");
            return;
        }

        System.out.println("Modules actifs: " +
                (runVehicles ? "✅VEHICULES " : "❌VEHICULES ") +
                (runIncidents ? "✅INCIDENTS" : "❌INCIDENTS"));

        // 1. Démarrer le gestionnaire de véhicules (Module 1)
        if (runVehicles) {
            VehicleManager vehicleManager = new VehicleManager();
            vehicleManager.start();
        }

        // 2. Démarrer le simulateur d'incidents (Module 2)
        if (runIncidents) {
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
        }

        // Empêcher la fin du programme
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
