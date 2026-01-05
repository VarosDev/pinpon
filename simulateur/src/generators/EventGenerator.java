package generators;

public class EventGenerator {

    public String getNextTargetEndpoint() {
        // Pour l'instant, on retourne fixe.
        // Plus tard : Random entre /api/test, /api/casernes, etc.
        return "/api/casernes";
    }
}
