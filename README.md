# Guide Git & GitLab

Guide pratique pour configurer Git, travailler avec des branches et collaborer via GitLab.

---

## 1.1. Cloner un dépôt (SSH recommandé)

### 🔐 Avec SSH (recommandé)
```bash
git clone git@gitlab.com:pinpon-group/pinpon.git
```

## 1. Configuration SSH

Si SSH n'est pas configuré sur votre machine :

```bash
# Créer une clé SSH
ssh-keygen -t ed25519 -C "votre.email@example.com"

# Afficher la clé publique
cat ~/.ssh/id_ed25519.pub
```

Ensuite, ajoutez la clé dans **GitLab → Preferences → SSH Keys → Add key**.

---

## 2. Configuration Git

### Configuration globale (tous les projets)

```bash
git config --global user.name "VotreNom"
git config --global user.email "votre.email@example.com"
git config --global core.editor "code --wait"  # VSCode comme éditeur
```

Pour vérifier : `git config --global --list`

### Configuration locale (projet spécifique)

```bash
git config --local user.name "NomProjet"
git config --local user.email "email@exemple.com"
```

---

## 3. Convention de nommage des branches

Format : `type/sujet`

| Type | Usage |
|------|-------|
| `feature/` | Nouvelle fonctionnalité |
| `bugfix/` | Correction non urgente |
| `hotfix/` | Correction urgente en production |
| `refactor/` | Amélioration de code |
| `docs/` | Documentation |
| `test/` | Tests |

**Exemples :**
- `feature/backend-auth`
- `feature/frontend-login`
- `bugfix/mauvais-token`
- `hotfix/crash-payment`
- `docs/readme-update`

> ⚠️ Ne jamais créer une branche appelée seulement `feature` ou `bugfix`.  
> Le `/` n'indique pas une hiérarchie, c'est simplement une convention de nommage.

---

## 4. Commandes Git essentielles

```bash
# Vérifier l'état du projet
git status

# Ajouter des fichiers
git add fichier.txt
git add .               # Ajouter tous les fichiers

# Faire un commit
git commit -m "Message clair"
```

---

## 5. Travail avec les branches

```bash
# Créer une nouvelle branche
git switch -c feature/mon-feature

# Changer de branche
git switch main

# Lister les branches
git branch              # Locales
git branch -r           # Distantes
git branch -a           # Toutes

# Pousser une branche vers GitLab
git push --set-upstream origin feature/mon-feature

# Supprimer une branche localement
git branch -d feature/mon-feature

# Supprimer une branche sur GitLab
git push origin --delete feature/mon-feature
```

---

## 6. Merge & Merge Requests

### Fusionner en local

```bash
git switch main
git pull origin main
git merge feature/mon-feature
git push origin main
```

### Créer une Merge Request sur GitLab

1. Pousser la branche : `git push --set-upstream origin feature/mon-feature`
2. Aller sur **GitLab → Merge Requests**
3. Cliquer sur **New Merge Request**
4. Sélectionner : Source = `feature/mon-feature`, Target = `main`
5. Rédiger la description → **Create Merge Request**
6. Assigner un reviewer → **Merge**

---

## 7. Résolution de conflits

Quand Git indique un conflit (`CONFLICT ...`) :

```bash
# 1. Éditer manuellement les fichiers en conflit
# 2. Ajouter les fichiers corrigés
git add .

# 3. Valider
git commit
```

Pour annuler une tentative de merge : `git merge --abort`

---

## 8. Mise à jour du projet

```bash
# Récupérer et fusionner automatiquement
git pull

# Récupérer sans fusionner
git fetch
```

---

## 9. Commandes utiles

```bash
# Historique lisible
git log --oneline --graph --decorate

# Mettre de côté des modifications (stash)
git stash
git stash pop

# Rebase (mettre à jour proprement une branche)
git switch feature/mon-feature
git rebase main
```

---

## 10. Workflow recommandé

```
1. Créer une branche       →  git switch -c feature/xxx
2. Développer et commit    →  git add . && git commit -m "..."
3. Pousser                 →  git push --set-upstream origin feature/xxx
4. Merge Request           →  GitLab → MR vers main
5. Supprimer la branche    →  Après le merge
```