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
    *   Assurez-vous que le fichier `.env` est présent à la racine (copiez `.env.example` si nécessaire).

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
