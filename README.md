# PinPon - Système de Gestion d'Interventions d'Urgence (SDMIS)

Bienvenue sur le projet **PinPon**. Ce système complet a pour but de gérer et simuler des interventions d'urgence (pompiers). Il est composé de plusieurs micro-services interconnectés.

---

## Informations pour l'évaluation

### Structure des dépôts

| Dépôt | Description | URL |
|-------|-------------|-----|
| **pinpon** (ce dépôt) | Dépôt principal - Contient l'ensemble du projet (Backend, Frontend, Simulateur, Decision Engine) | `https://gitlab.com/pinpon-group/pinpon` |

> **Note** : Tout le code source est centralisé dans ce dépôt unique (monorepo).

### Branche à consulter

| Dépôt | Branche principale |
|-------|-------------------|
| pinpon | `main` |

> Pour voir les dernières fonctionnalités en cours de développement, vous pouvez aussi consulter la branche `preprod`.

### Localisation de la documentation

| Document | Emplacement |
|----------|-------------|
| Documentation technique | Ce fichier README.md |
| Documentation API (Swagger) | `http://localhost:8000/docs` (après démarrage des services) |
| Documentation projet (cahier des charges, comptes-rendus, schémas) | Fichiers Teams du groupe PinPon |

---

## Architecture du Projet

Le projet est divisé en 5 composants principaux :

1.  **Backend API (FastAPI)** (`/FastAPI`)
    *   API REST principale gérant les données (interventions, véhicules, casernes, etc.).
    *   Authentification via Keycloak.
    *   Communique avec la base de données PostgreSQL et le broker RabbitMQ.

2.  **Frontend (React/Vite)** (`/app`)
    *   Interface utilisateur pour les opérateurs.
    *   Tableau de bord, cartographie (Leaflet), gestion des ressources.

3.  **Simulateur (Java)** (`/simulateur`)
    *   Simule le déplacement des véhicules et l'évolution des interventions en temps réel.
    *   Consomme les messages du Backend et met à jour les coordonnées.

4.  **Moteur de Décisio (Java)** (`/decision-engine`)
    *   Analyse les alertes et les ressources disponibles pour proposer/assigner les meilleurs véhicules.

5.  **Services Tiers**
    *   **PostgreSQL/PostGIS** : Base de données spatiale.
    *   **RabbitMQ** : Bus de messages pour la communication asynchrone (AMQP).
    *   **Keycloak** : Gestionnaire d'identité et d'accès (IAM).
    *   **pgAdmin** : Interface de gestion pour PostgreSQL.

## 🚀 Installation et Démarrage Rapide

### Prérequis
*   [Docker](https://www.docker.com/products/docker-desktop) et [Docker Compose](https://docs.docker.com/compose/install/).

### Démarrage avec Docker Compose

C'est la méthode recommandée pour lancer tout l'environnement.

1.  **Cloner le dépôt :**
    ```bash
    git clone https://gitlab.com/pinpon-group/pinpon.git
    cd pinpon
    ```

2.  **Configurer les variables d'environnement :**
    *   Le fichier `.env` est INDISPENSABLE. Un modèle est fourni : `.env.example`.
    *   Copiez-le et ajustez les valeurs (ports, credentials) :
        ```bash
        cp .env.example .env
        ```
3.  **Lancer les services :**
    ```bash
    docker-compose up -d --build
    ```
    *   L'option `--build` force la reconstruction des images locales.

4.  **Accéder aux services :**
    *   **Frontend** : [http://localhost:3000](http://localhost:3000)
    *   **Backend API (Swagger)** : [http://localhost:8000/docs](http://localhost:8000/docs)
    *   **pgAdmin** : [http://localhost:5050](http://localhost:5050)
    *   **RabbitMQ Management** : [http://localhost:15672](http://localhost:15672)

## 🛠️ Développement et Tests

### Backend (FastAPI)

Pour développer sur le backend hors Docker :

```bash
cd FastAPI
# Créer un venv
python -m venv venv
source venv/bin/activate  # ou venv\Scripts\activate sous Windows
# Installer les dépendances
pip install -r requirements.txt
# Lancer le serveur de dev
uvicorn app.main:app --reload
```

**Tests et Linting :**
```bash
# Linter le code
pylint app/
# Lancer les tests
pytest
```

### Frontend (React)

Pour développer sur le frontend hors Docker :

```bash
cd app
npm install
npm run dev
```

**Linting :**
```bash
npm run lint
```

### Simulateur (Java)

Le simulateur est conçu pour s'exécuter localement (hors Docker) afin de pouvoir communiquer avec les périphériques matériels (Micro:bit via port Série/USB).

**Lancement rapide (Windows / PowerShell) :**

Le script `run_local.ps1` automatise tout le processus (téléchargement des dépendances, compilation, et lancement).

```powershell
cd simulateur
./run_local.ps1
```

Vous pouvez également lancer des modules spécifiques via des arguments :
*   `./run_local.ps1 -v` : Lance uniquement le gestionnaire de **Véhicules**.
*   `./run_local.ps1 -i` : Lance uniquement le générateur d'**Incidents**.
*   `./run_local.ps1` (sans argument) : Lance TOUT (Véhicules + Incidents).

> **Note** : Ce script charge automatiquement la configuration depuis le fichier `.env` à la racine du projet. Assurez-vous que le port série (ex: `COM3`) est correctement configuré si vous utilisez un Micro:bit.


### Micro:bit (Code Embarqué)

Le code C++ pour le Micro:bit se trouve dans le dossier `microbit-samples/source`.
Il implémente la communication série chiffrée avec le simulateur.

*   **Fichiers clés** : `main.cpp`, `crypto.cpp`
*   **Compilation** : Utilise l'environnement `yotta` (standard Micro:bit v1) ou compatible.
*   **Flash** : Copiez le fichier `.hex` généré sur le lecteur du Micro:bit.

### Tests API (Postman)

Une collection Postman complète est disponible pour tester les API manuellement.

*   **Emplacement** : `postman/Pinpon_API.postman_collection.json`
*   **Utilisation** : Importez ce fichier dans Postman pour accéder aux requêtes pré-configurées (Auth, Incidents, Véhicules...).

## ⚙️ CI/CD (GitLab CI)

Le projet dispose d'un pipeline d'intégration continue configuré dans `.gitlab-ci.yml`.

### Stages
1.  **build-check** :
    *   **Frontend** : Installation des dépendances, Linting, et Build de production.
    *   **Backend** : Installation des dépendances, Linting (`pylint`), et Tests unitaires (`pytest`).
    *   **Simulateur & Decision Engine** : Compilation du code Java.

2.  **package** :
    *   Construction des images Docker pour tous les services (Front, Back, Simu, Decision).



---
*Ce projet a été développé dans le cadre du projet PinPon.*
