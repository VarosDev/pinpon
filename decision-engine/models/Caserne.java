package models;

import java.util.List;

public record Caserne(
    int idCaserne,
    String nomCaserne,
    double latitude,
    double longitude,
    List<Vehicule> vehiculesDisponibles
) {}
