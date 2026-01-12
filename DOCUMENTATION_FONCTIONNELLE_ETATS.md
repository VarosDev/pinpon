# Documentation Fonctionnelle des États du Système PinPon

Cette documentation décrit les différents états des entités principales du système (Incidents, Interventions, Véhicules) et les règles de transition entre ces états.

## 1. Vue d'ensemble

Le système repose sur trois entités interconnectées dont les états évoluent de manière synchronisée lors du déroulement d'une opération de secours.

*   **Incident** : L'événement signalant un besoin de secours (ex: Incendie).
*   **Intervention** : La mission opérationnelle créée pour répondre à un incident.
*   **Véhicule** : Les ressources matérielles engagées sur l'intervention.

## 2. États des Incidents

L'incident représente le cycle de vie de l'événement, de sa détection à sa résolution.

**Source de vérité** : Base de données (table `Incident`) et Validation API (`En attente`, `En cours`, `Terminé`, `Annulé`, `Nouveau`).

| État | Description | Trigger / Cause |
| :--- | :--- | :--- |
| **Nouveau** | L'incident vient d'être créé par le simulateur ou un utilisateur, mais n'est pas encore traité. | Création via API (`POST /incidents`) |
| **En attente** | L'incident est validé et en attente d'affectation de ressources. | Validation manuelle ou automatique (Logique métier) |
| **En cours** | Des secours sont en route ou sur place. L'opération est active. | Au moins un véhicule quitte la caserne pour cet incident. |
| **Terminé** | L'incident est résolu, il n'y a plus de risque. | Clôture de l'intervention (tous les véhicules rentrés). |
| **Annulé** | L'incident a été déclaré comme fausse alerte ou annulé manuellement. | Action opérateur. |

### Diagramme de transition (Incident)

```mermaid
stateDiagram-v2
    [*] --> Nouveau
    Nouveau --> EnAttente: Validation
    Nouveau --> Annulé: Fausse alerte
    EnAttente --> EnCours: Départ Véhicule (Intervention commence)
    EnCours --> Terminé: Fin de l'intervention
    Terminé --> [*]
```

## 3. États des Interventions

L'intervention suit le déroulement opérationnel des secours. Elle est liée à un incident.

**Source de vérité** : Base de données (table `Intervention`) et `VehicleManager.java`.

| État | Description | Trigger / Cause |
| :--- | :--- | :--- |
| **(Non défini)** | À la création, avant affectation. | Création de l'intervention. |
| **En route** | Les véhicules assignés sont en déplacement vers le lieu du sinistre. | `VehicleManager`: Un véhicule passe à l'état `MOVING_TO_INCIDENT`. |
| **Sur lieu** | Les véhicules sont arrivés à l'adresse du sinistre. | `VehicleManager`: Le véhicule arrive aux coordonnées cibles. |
| **Retour caserne** | La mission sur place est finie, les véhicules rentrent. | `VehicleManager`: Après délai sur site (10s), le véhicule repart. |
| **TERMINE** | L'intervention est close, tous les moyens sont désengagés. | `VehicleManager`: Le véhicule arrive à sa caserne d'origine. |

### Diagramme de transition (Intervention)

```mermaid
stateDiagram-v2
    [*] --> EnRoute: Départ Caserne
    EnRoute --> SurLieu: Arrivée Site
    SurLieu --> RetourCaserne: Fin action sur site (Timer 10s)
    RetourCaserne --> TERMINE: Arrivée Caserne
    TERMINE --> [*]
```

## 4. États des Véhicules

Le véhicule possède deux types d'états : un état "Logistique" en base de données et un état "Simulation" interne moteur physique.

### A. États BDD (Table `Vehicule`)

Ces états sont utilisés pour la disponibilité et l'affichage dans l'interface de gestion.

| État | Description | Trigger |
| :--- | :--- | :--- |
| **Disponible** | Le véhicule est en caserne, prêt à partir. | Initialisation ou Retour de mission réussi. |
| **En intervention** | Le véhicule est engagé sur une mission (trajet aller, sur place, ou retour). | Départ vers un incident. |
| **En maintenance** | Le véhicule est indisponible pour cause technique. | Action manuelle (Gestion de parc). |

### B. États Simulation (Interne `VehicleManager`)

Ces états pilotent le comportement du véhicule dans le simulateur.

| État Interne | Correspondance BDD | Comportement |
| :--- | :--- | :--- |
| `IDLE` | **Disponible** | Le véhicule ne bouge pas, attend une affectation. |
| `MOVING_TO_INCIDENT` | **En intervention** | Calcule un itinéraire et se déplace vers les coordonnées de l'incident. |
| `WAITING_ON_SITE` | **En intervention** | Reste statique aux coordonnées de l'incident (simule l'action). Actuellement fixé à 10s. |
| `RETURNING` | **En intervention** | Calcule un itinéraire et se déplace vers les coordonnées de sa caserne d'attache. |

### Diagramme de transition (Véhicule)

```mermaid
stateDiagram-v2
    state "Disponible (Caserne)" as Dispo
    state "En Intervention" as Interv {
        MOVING_TO_INCIDENT --> WAITING_ON_SITE: Arrivée
        WAITING_ON_SITE --> RETURNING: Fin mission
    }
    
    [*] --> Dispo
    Dispo --> MOVING_TO_INCIDENT: Affectation & Départ
    RETURNING --> Dispo: Arrivée Caserne
```

## 5. Synthèse des interactions (Cycle complet)

Voici comment les états se synchronisent lors d'une boucle de simulation standard.

1.  **Changement**: `VehicleManager` détecte une affectation (`Vehicule_Intervention`).
    *   **Action**: Le véhicule passe de `IDLE` à `MOVING_TO_INCIDENT`.
    *   **Mise à jour BDD**:
        *   `Vehicule.statut` -> **"En intervention"**
        *   `Intervention.statut` -> **"En route"**
        *   `Incident.statut` -> **"En cours"**

2.  **Changement**: Le véhicule arrive sur les lieux.
    *   **Action**: Le véhicule passe de `MOVING_TO_INCIDENT` à `WAITING_ON_SITE`.
    *   **Mise à jour BDD**:
        *   `Intervention.statut` -> **"Sur lieu"**

3.  **Changement**: Le temps d'action sur place est écoulé (10s).
    *   **Action**: Le véhicule passe de `WAITING_ON_SITE` à `RETURNING`.
    *   **Mise à jour BDD**:
        *   `Intervention.statut` -> **"Retour caserne"**

4.  **Changement**: Le véhicule arrive à la caserne.
    *   **Action**: Le véhicule passe de `RETURNING` à `IDLE`.
    *   **Mise à jour BDD**:
        *   `Vehicule.statut` -> **"Disponible"**
        *   `Intervention.statut` -> **"TERMINE"** (et `heure_fin` est remplie)
        *   `Incident.statut` -> **"Terminé"**
        *   La liaison `Vehicule_Intervention` est supprimée.
