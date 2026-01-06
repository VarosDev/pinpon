package models;

import java.util.List;

public record DecisionResult(
    int idIncident,
    int idCaserneChoisie,
    List<Integer> idsVehiculesAssignes,
    double score,
    double distance
) {}
