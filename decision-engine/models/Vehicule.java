package models;

public record Vehicule(
    int idVehicule,
    String immatriculation,
    int idTypeEngin,
    String statut,
    int idCaserne,
    String nomTypeEngin  // VSAV, FPT, etc.
) {}
