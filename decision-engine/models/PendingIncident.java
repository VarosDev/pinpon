package models;

import java.time.LocalDateTime;

/**
 * Représente un incident en attente d'affectation de véhicules
 */
public record PendingIncident(
    Incident incident,
    LocalDateTime addedAt,
    int retryCount
) implements Comparable<PendingIncident> {

    /**
     * Comparaison basée sur la priorité (score décroissant)
     * Les incidents critiques sont traités en premier
     */
    @Override
    public int compareTo(PendingIncident other) {
        // D'abord par priorité (id_priorite plus petit = plus urgent)
        int priorityCompare = Integer.compare(
            this.incident.idPriorite(),
            other.incident.idPriorite()
        );

        if (priorityCompare != 0) {
            return priorityCompare;
        }

        // Si même priorité, le plus ancien en premier
        return this.addedAt.compareTo(other.addedAt);
    }

    /**
     * Crée un nouveau PendingIncident avec un compteur de retry incrémenté
     */
    public PendingIncident withIncrementedRetry() {
        return new PendingIncident(incident, addedAt, retryCount + 1);
    }
}
