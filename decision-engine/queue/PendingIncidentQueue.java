package queue;

import models.Incident;
import models.PendingIncident;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * File d'attente thread-safe avec priorités pour les incidents en attente
 * Les incidents critiques sont traités en premier
 */
public class PendingIncidentQueue {
    private static final Logger logger = LoggerFactory.getLogger(PendingIncidentQueue.class);

    // PriorityQueue pour trier automatiquement par priorité
    private final PriorityQueue<PendingIncident> queue = new PriorityQueue<>();
    private final Lock lock = new ReentrantLock();

    /**
     * Ajoute un incident à la file d'attente
     */
    public void add(Incident incident) {
        lock.lock();
        try {
            PendingIncident pending = new PendingIncident(
                incident,
                LocalDateTime.now(),
                0
            );
            queue.offer(pending);

            logger.warn("Incident {} added to pending queue (priority: {}, urgence: {}). Queue size: {}",
                incident.idIncident(),
                incident.idPriorite(),
                incident.niveauUrgence(),
                queue.size()
            );
        } finally {
            lock.unlock();
        }
    }

    /**
     * Récupère et retire le prochain incident (le plus prioritaire)
     * @return Le prochain incident ou null si la file est vide
     */
    public PendingIncident poll() {
        lock.lock();
        try {
            return queue.poll();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Récupère le prochain incident sans le retirer
     * @return Le prochain incident ou null si la file est vide
     */
    public PendingIncident peek() {
        lock.lock();
        try {
            return queue.peek();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Retourne tous les incidents en attente (pour réessayer l'affectation)
     * @return Liste de tous les incidents en attente
     */
    public List<PendingIncident> getAllPending() {
        lock.lock();
        try {
            return new ArrayList<>(queue);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Retire un incident spécifique de la file
     * @param incidentId ID de l'incident à retirer
     * @return true si l'incident a été retiré, false sinon
     */
    public boolean remove(int incidentId) {
        lock.lock();
        try {
            boolean removed = queue.removeIf(p -> p.incident().idIncident() == incidentId);
            if (removed) {
                logger.info("Incident {} removed from pending queue. Queue size: {}",
                    incidentId, queue.size());
            }
            return removed;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Retourne la taille actuelle de la file
     */
    public int size() {
        lock.lock();
        try {
            return queue.size();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Vérifie si la file est vide
     */
    public boolean isEmpty() {
        lock.lock();
        try {
            return queue.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Vide complètement la file d'attente
     */
    public void clear() {
        lock.lock();
        try {
            int size = queue.size();
            queue.clear();
            logger.info("Pending queue cleared ({} incidents removed)", size);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Récupère des statistiques sur la file d'attente
     */
    public String getStats() {
        lock.lock();
        try {
            if (queue.isEmpty()) {
                return "Pending queue: empty";
            }

            // Compter par niveau d'urgence
            long critique = queue.stream()
                .filter(p -> "Critique".equals(p.incident().niveauUrgence()))
                .count();
            long urgent = queue.stream()
                .filter(p -> "Urgent".equals(p.incident().niveauUrgence()))
                .count();
            long normal = queue.stream()
                .filter(p -> "Normal".equals(p.incident().niveauUrgence()))
                .count();
            long faible = queue.stream()
                .filter(p -> "Faible".equals(p.incident().niveauUrgence()))
                .count();

            return String.format(
                "Pending queue: %d incidents (Critique: %d, Urgent: %d, Normal: %d, Faible: %d)",
                queue.size(), critique, urgent, normal, faible
            );
        } finally {
            lock.unlock();
        }
    }
}
