public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("🚒 Simulateur démarré...");

        while (true) {
            System.out.println("Simulation en cours...");
            Thread.sleep(3000); // pause 3s pour éviter 100% CPU
        }
    }
}
