# Partie Micro:bit <-> serveur python

Permet de transférer des messages d'alerte entre 2 micro:bit pour simuler l'envoi de données GPS d'un camion

## Fonctionnalités

- **Code micro:bit (C/C++)**
  - Envoie des messages chiffrés ou non
  - Utilise `uBit.serial.send()` pour communiquer avec le serveur Python
  - Réception / émission radio entre micro:bit

- **Serveur Python (`server.py`)**
  - Lit les données envoyées par la micro:bit via USB
  - Affiche les messages ligne par ligne
  - Possibilité d’envoyer des commandes vers la micro:bit