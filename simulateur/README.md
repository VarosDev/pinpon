# 🚒 Documentation Technique du Simulateur (Java)

Ce document explique le fonctionnement du simulateur, conçu pour être simple et modulaire.

## 📂 Structure du projet

Le code source se trouve dans le dossier `src/` :

```text
src/
├── Main.java              # 1. Le point de départ
├── core/
│   └── SimulationEngine.java  # 2. Le moteur (cœur du programme)
├── http/
│   └── ApiClient.java         # 3. L'outil pour parler au réseau
└── generators/
    └── EventGenerator.java    # 4. Le cerveau qui décide quoi faire
```

---

## 🔍 Explication détaillée des fichiers

### 1. `Main.java` (Le Patron)
C'est le point d'entrée du programme.
- **Rôle** : Il lit la configuration (l'URL de l'API) et démarre le moteur.
- **Code clé** :
  ```java
  public static void main(String[] args) { ... }
  ```
  En Java, tout commence toujours par la méthode `main`.

### 2. `core/SimulationEngine.java` (Le Moteur)
C'est lui qui gère le temps et la répétition.
- **Rôle** : Il orchestre tout. Il demande au *Générateur* "Que doit-on faire ?" puis demande au *Client API* "Envoie cette requête".
- **Concept clé : `ScheduledExecutorService`**
  C'est un chronomètre intelligent. Au lieu de faire une boucle infinie (`while true`) qui bloque l'ordinateur, on lui dit "Exécute cette tâche toutes les 3 secondes".
  ```java
  scheduler.scheduleAtFixedRate( ... , 0, 3, TimeUnit.SECONDS);
  ```

### 3. `http/ApiClient.java` (Le Téléphone)
Il ne sait rien de la simulation, il sait juste envoyer des messages.
- **Rôle** : Envoyer des requêtes HTTP (GET, POST...) et afficher la réponse.
- **Concept clé : `HttpClient`**
  C'est l'outil standard de Java (depuis Java 11) pour aller sur internet.

### 4. `generators/EventGenerator.java` (Le Scénariste)
C'est ici que réside "l'intelligence" métier.
- **Rôle** : Décider quelle sera la prochaine action.
- **Exemple** : Aujourd'hui il retourne toujours `/api/casernes`. Demain, vous pourrez modifier ce fichier pour qu'il retourne aléatoirement `/api/vehicules` ou `/api/intervention`, sans avoir à toucher au reste du code.

---

## 🛠 Comment ça marche ensemble ?

1. `Main` lance `SimulationEngine`.
2. Toutes les 3 secondes, `SimulationEngine` se réveille.
3. Il appelle `EventGenerator.getNextTargetEndpoint()` → récupère *"/api/casernes"*.
4. Il appelle `ApiClient.sendGet("/api/casernes")`.
5. `ApiClient` envoie la requête à FastAPI et affiche la réponse dans la console.
