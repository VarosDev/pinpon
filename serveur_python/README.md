# Serveur Python – Relais GPS Micro:bit → API

## Description générale

Ce projet implémente un serveur Python chargé de :

1. Recevoir des trames GPS via liaison série (UART) depuis un micro:bit
2. Parser et valider les données GPS reçues
3. Gérer l’authentification via Keycloak (OAuth2)
4. Envoyer les coordonnées GPS vers une API REST sécurisée
5. Gérer automatiquement l’expiration du token (re-génération en cas de 401)

Le serveur agit comme un pont fiable entre des microcontrôleurs (micro:bit) et une API backend.

---

## Architecture globale

Micro:bit (radio)
↓
Micro:bit (UART)
↓
Serveur Python
↓
Keycloak (token OAuth2)
↓
API GPS sécurisée

---

## Format des données

### Trames reçues via UART

Chaque ligne reçue doit être au format :

```

id_vehicule;latitude;longitude\n

```

Exemple :
```

12;48.8566;2.3522

```

### Payload envoyé à l’API

L’API attend une liste JSON, même pour un seul véhicule :

```json
[
  {
    "id_vehicule": 12,
    "latitude": 48.8566,
    "longitude": 2.3522
  }
]
```

---

## Authentification (Keycloak)

* Le serveur utilise le grant type `password`
* Un token d’accès est généré au premier envoi
* En cas de réponse `401 Unauthorized` :

  * Le token est automatiquement régénéré
  * La requête est rejouée

Aucune action manuelle n’est nécessaire.

---

## Fonctionnement du serveur Python

### 1. Initialisation

* Chargement des variables d’environnement depuis `.env`
* Initialisation du port série (UART)
* Lancement d’un thread de debug optionnel

### 2. Réception série

* Lecture du buffer série
* Reconstruction des lignes complètes (`\n`)
* Parsing sécurisé des trames GPS

### 3. Envoi vers l’API

* Génération ou réutilisation du token Keycloak
* Construction du payload JSON
* Envoi HTTP POST
* Gestion automatique des erreurs (timeout, 401, etc.)

---

## Dépendances

### Dépendances Python

| Librairie       | Rôle                         |
| --------------- | ---------------------------- |
| `pyserial`      | Communication UART           |
| `requests`      | Requêtes HTTP                |
| `python-dotenv` | Chargement du fichier `.env` |

---

## Installation

### Pré-requis

* Python **3.9** ou supérieur
* Accès à un port série (USB / COM)
* Keycloak configuré
* API GPS accessible

---

### Cloner le projet

```bash
git clone <url_du_repo>
cd <nom_du_projet>
```

---

### Créer un environnement virtuel (recommandé)

```bash
python -m venv venv
```

Activation :

* **Windows**

```bash
venv\Scripts\activate
```

* **Linux / macOS**

```bash
source venv/bin/activate
```

---

### Installer les dépendances

```bash
pip install pyserial requests python-dotenv
```

---

## Configuration (.env)

Créer un fichier `.env` à la racine du projet :

```env
# UART
SERIAL_PORT=COM4

# API
API_GPS=https://exemple.api/gps

# Keycloak
KEYCLOAK_URL=https://keycloak.exemple.com
KEYCLOAK_REALM=mon_realm
KEYCLOAK_CLIENT_ID=mon_client
KEYCLOAK_CLIENT_SECRET=mon_secret
KEYCLOAK_PYTHON_USER=python_user
KEYCLOAK_PYTHON_PASSWORD=mot_de_passe
```

---

## Lancer le serveur

```bash
python server.py
```

Affichage attendu :

```
Initialisation du port série...
Ctrl-C pour quitter.
```

---

## Debug

* Les trames reçues sont affichées dans le terminal
* Les erreurs de parsing ou d’API sont loguées
* Un thread permet d’envoyer manuellement des messages UART pour test