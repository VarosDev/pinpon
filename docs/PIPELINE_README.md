# Guide de la Pipeline CI/CD - Projet PinPon

## Qu'est-ce qu'une Pipeline CI/CD ?

### Les bases
**CI/CD** signifie **Continuous Integration / Continuous Delivery** (Intégration Continue / Livraison Continue).

Imaginez que vous travaillez en équipe sur un projet. Chaque fois que quelqu'un ajoute du nouveau code :
- **CI (Intégration Continue)** : Le système vérifie automatiquement que le nouveau code fonctionne correctement (compilation, tests)
- **CD (Livraison Continue)** : Le système prépare automatiquement le code pour être déployé (création d'images Docker, packaging)

**Pourquoi c'est utile ?**
- Détecte les erreurs tôt (avant qu'elles arrivent en production)
- Évite les "ça marche sur ma machine mais pas ailleurs"
- Automatise les tâches répétitives
- Donne confiance lors des mises à jour

### Comment ça marche concrètement ?

Quand vous faites un `git push` vers GitLab, le serveur GitLab :
1. Détecte le nouveau code
2. Lit le fichier `.gitlab-ci.yml` (la "recette" de la pipeline)
3. Exécute automatiquement les étapes définies dans ce fichier
4. Vous indique si tout s'est bien passé ou s'il y a des erreurs

---

## Architecture du Projet PinPon

Votre projet est composé de **4 microservices** :

```
┌─────────────────────────────────────────────────┐
│                  Projet PinPon                  │
├─────────────────────────────────────────────────┤
│                                                 │
│  ┌──────────────┐  ┌──────────────┐            │
│  │   Frontend   │  │   Backend    │            │
│  │  (React/JS)  │  │   (FastAPI)  │            │
│  │   Node.js    │  │    Python    │            │
│  └──────────────┘  └──────────────┘            │
│                                                 │
│  ┌──────────────┐  ┌──────────────┐            │
│  │  Simulateur  │  │   Decision   │            │
│  │    (Java)    │  │   Engine     │            │
│  │              │  │    (Java)    │            │
│  └──────────────┘  └──────────────┘            │
│                                                 │
└─────────────────────────────────────────────────┘
```

Chaque composant utilise un **langage différent**, ce qui rend la pipeline intéressante !

---

## Structure de la Pipeline

La pipeline est organisée en **2 stages (étapes)** qui s'exécutent séquentiellement :

```
Stage 1: BUILD-CHECK → Stage 2: PACKAGE
```

### 📋 Stage 1 : BUILD-CHECK

**Objectif** : Vérifier que chaque composant compile correctement

Cette étape contient **4 jobs** (tâches) qui s'exécutent **en parallèle** :

#### 1. `frontend-build-check`
```yaml
image: node:20-alpine
```
- **Qu'est-ce qu'une image ?** C'est comme un "ordinateur virtuel" avec Node.js déjà installé
- **Que fait ce job ?**
  - Va dans le dossier `app/`
  - Installe les dépendances avec `npm ci` (version stricte de `npm install`)
  - Compile le projet React avec `npm run build`
- **Cache** : Sauvegarde `node_modules/` pour accélérer les prochaines exécutions

#### 2. `backend-build-check`
```yaml
image: python:3.12-slim
```
- **Image** : Python 3.12 pré-installé
- **Que fait ce job ?**
  - Va dans le dossier `FastAPI/`
  - Installe les dépendances Python avec `pip install -r requirements.txt`
- **Note** : Des tests pourraient être ajoutés ici (ligne 27-29 commentées)

#### 3. `simulator-build-check`
```yaml
image: eclipse-temurin:21-jdk
```
- **Image** : Java 21 JDK (compilateur Java)
- **Que fait ce job ?**
  - Va dans le dossier `simulateur/`
  - Compile le code Java : `javac -d out -sourcepath src src/Main.java`

#### 4. `decision-engine-build-check`
```yaml
image: eclipse-temurin:21-jdk
```
- **Image** : Java 21 JDK
- **Que fait ce job ?**
  - Va dans le dossier `decision-engine/`
  - Compile le fichier Java : `javac DecisionEngine.java`

---

### 📦 Stage 2 : PACKAGE

**Objectif** : Vérifier que les images Docker se construisent correctement

#### `docker-build`
```yaml
image: docker:24.0.5
services:
  - docker:24.0.5-dind
```

**Qu'est-ce que Docker ?**
Docker permet de créer des "conteneurs" - des packages autonomes contenant votre application et tout ce dont elle a besoin pour fonctionner (système d'exploitation, dépendances, code).

**Qu'est-ce que `dind` (Docker-in-Docker) ?**
C'est une technique pour exécuter Docker à l'intérieur d'un conteneur Docker. Nécessaire car le job de la pipeline s'exécute déjà dans un conteneur !

**Que fait ce job ?**
Construit les 4 images Docker :
```bash
docker build -t pinpon-front ./app
docker build -t pinpon-fastapi ./FastAPI
docker build -t pinpon-simulateur ./simulateur
docker build -t pinpon-decision-engine ./decision-engine
```

Chaque commande :
- `-t pinpon-xxx` : Donne un nom à l'image
- `./dossier` : Indique où trouver le `Dockerfile` (recette de l'image)

---

## Workflow Complet

Voici ce qui se passe quand vous faites un `git push` :

```
┌─────────────────────────────────────────────────────┐
│  1. git push                                        │
│     └─> GitLab reçoit votre code                   │
└─────────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────┐
│  2. STAGE: BUILD-CHECK (jobs en parallèle)          │
│                                                     │
│     ┌───────────────┐  ┌───────────────┐           │
│     │ Frontend      │  │ Backend       │           │
│     │ (Node.js)     │  │ (Python)      │           │
│     └───────────────┘  └───────────────┘           │
│                                                     │
│     ┌───────────────┐  ┌───────────────┐           │
│     │ Simulator     │  │ Decision Eng. │           │
│     │ (Java)        │  │ (Java)        │           │
│     └───────────────┘  └───────────────┘           │
│                                                     │
│     Si UN job échoue → Pipeline s'arrête ❌         │
│     Si TOUS réussissent → Passage au stage 2 ✅     │
└─────────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────┐
│  3. STAGE: PACKAGE                                  │
│                                                     │
│     ┌─────────────────────────────────┐            │
│     │  Construction des 4 images      │            │
│     │  Docker en séquence             │            │
│     └─────────────────────────────────┘            │
│                                                     │
│     Si la construction échoue → ❌                  │
│     Si tout réussit → ✅                            │
└─────────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────┐
│  4. Résultat                                        │
│     - Badge vert : Tout fonctionne ✅               │
│     - Badge rouge : Il y a un problème ❌           │
└─────────────────────────────────────────────────────┘
```

---

## Concepts Clés à Retenir

### 1. **Stages** (Étapes)
Groupes de jobs qui s'exécutent séquentiellement. Ici :
- `build-check` → `package`

### 2. **Jobs** (Tâches)
Tâches individuelles dans un stage. Les jobs d'un même stage s'exécutent **en parallèle**.

### 3. **Image**
Environnement d'exécution pour un job. Chaque job démarre avec un environnement propre.

### 4. **Script**
Commandes à exécuter (comme dans un terminal).

### 5. **Cache**
Sauvegarde de fichiers entre les exécutions pour accélérer la pipeline (ex: `node_modules/`).

### 6. **Services**
Conteneurs supplémentaires nécessaires au job (ex: `docker:dind` pour exécuter Docker).

---

## Améliorations Possibles

Votre pipeline est fonctionnelle mais pourrait être enrichie :

### ✅ Tests automatisés
```yaml
- npm test          # Frontend
- pytest            # Backend
- mvn test          # Java
```

### ✅ Analyse de qualité de code
```yaml
- npm run lint      # Frontend
- pylint app/       # Backend
- checkstyle        # Java
```

### ✅ Stage de déploiement
```yaml
stages:
  - build-check
  - package
  - deploy          # Nouveau !
```

### ✅ Publication des images Docker
```yaml
script:
  - docker build -t registry.gitlab.com/user/project/front ./app
  - docker push registry.gitlab.com/user/project/front
```

### ✅ Exécution conditionnelle
```yaml
docker-build:
  only:
    - main          # Uniquement sur la branche main
    - tags          # Ou sur les tags
```

---

## Visualiser la Pipeline

Dans GitLab, vous pouvez voir l'exécution de la pipeline :

1. Allez dans votre projet GitLab
2. Menu latéral : **CI/CD → Pipelines**
3. Cliquez sur une pipeline pour voir :
   - Les stages
   - Les jobs et leur statut (✅ ou ❌)
   - Les logs de chaque job
   - Le temps d'exécution

---

## Déboguer une Pipeline en Échec

Si un job échoue :

1. **Cliquez sur le job rouge** dans l'interface GitLab
2. **Lisez les logs** (défilez vers le bas pour voir l'erreur)
3. **Identifiez la commande qui a échoué**
4. **Reproduisez localement** :
   ```bash
   # Exemple pour le frontend
   cd app
   npm ci
   npm run build
   ```
5. **Corrigez le problème** et `git push` à nouveau

---

## Questions Fréquentes

### Pourquoi utiliser Docker dans la pipeline ?
Docker garantit que vos applications fonctionneront de la même manière partout (dev, CI, production).

### La pipeline coûte-t-elle quelque chose ?
GitLab offre un quota gratuit de minutes CI/CD par mois. Au-delà, c'est payant.

### Puis-je exécuter la pipeline localement ?
Oui, avec `gitlab-runner` ou en utilisant Docker directement.

### Que se passe-t-il si je pousse sur une branche ?
La pipeline s'exécute sur **toutes les branches**, pas seulement `main`.

---

## Ressources Utiles

- [Documentation GitLab CI/CD](https://docs.gitlab.com/ee/ci/)
- [Référence .gitlab-ci.yml](https://docs.gitlab.com/ee/ci/yaml/)
- [Docker Documentation](https://docs.docker.com/)
- [Qu'est-ce que CI/CD ?](https://about.gitlab.com/topics/ci-cd/)

---

**Créé pour vous aider à comprendre la pipeline PinPon** 🚒
