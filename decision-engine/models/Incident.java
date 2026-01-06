package models;

public record Incident(
    int idIncident,
    String description,
    String adresseSinistre,
    int idTypeIncident,
    String statut,
    double latitude,
    double longitude,
    String codeTypeIncident,  // Code sinistre (SAP, INC, etc.)
    int idPriorite,
    String niveauUrgence      // Critique, Urgent, etc.
) {}
