-- ============================================
-- SCHEMA BASE DE DONNÉES - GESTION POMPIERS
-- Version corrigée avec INT AUTO_INCREMENT
-- ============================================

-- Suppression des tables existantes (ordre inverse des dépendances)
DROP TABLE IF EXISTS Vehicule_Intervention;
DROP TABLE IF EXISTS Intervention;
DROP TABLE IF EXISTS Incident;
DROP TABLE IF EXISTS Vehicule;
DROP TABLE IF EXISTS Users;
DROP TABLE IF EXISTS Brigade;
DROP TABLE IF EXISTS Caserne;
DROP TABLE IF EXISTS Type_incident;
DROP TABLE IF EXISTS Type_engin;
DROP TABLE IF EXISTS Priorite;

-- ============================================
-- TABLES SANS DÉPENDANCES
-- ============================================

CREATE TABLE Caserne (
    id_caserne SERIAL PRIMARY KEY,
    nom_caserne VARCHAR(100),
    adresse VARCHAR(255),
    ville VARCHAR(100),
    code_postal VARCHAR(10),
    latitude FLOAT,
    longitude FLOAT
);

CREATE TABLE Priorite (
    id_priorite SERIAL PRIMARY KEY,
    niveau_urgence VARCHAR(50),
    couleur VARCHAR(20)
);

CREATE TABLE Type_incident (
    id_type_incident SERIAL PRIMARY KEY,
    nom_type VARCHAR(100),
    code_sinistre VARCHAR(20)
);

CREATE TABLE Type_engin (
    id_engin SERIAL PRIMARY KEY,
    nom VARCHAR(100)
);

-- ============================================
-- TABLES AVEC DÉPENDANCES NIVEAU 1
-- ============================================

CREATE TABLE Brigade (
    id_brigade SERIAL PRIMARY KEY,
    nom_equipe VARCHAR(100),
    chef_equipe INT NULL,
    id_caserne INT,
    FOREIGN KEY (id_caserne) REFERENCES Caserne(id_caserne)
);

CREATE TABLE Incident (
    id_incident SERIAL PRIMARY KEY,
    description TEXT,
    adresse_sinistre VARCHAR(255),
    heure_appel TIMESTAMP,
    id_type_incident INT,
    statut VARCHAR(50),
    latitude FLOAT,
    longitude FLOAT,
    FOREIGN KEY (id_type_incident) REFERENCES Type_incident(id_type_incident)
);

-- ============================================
-- TABLES AVEC DÉPENDANCES NIVEAU 2
-- ============================================

CREATE TABLE Users (
    id_users SERIAL PRIMARY KEY,
    matricule VARCHAR(50),
    nom VARCHAR(100),
    prenom VARCHAR(100),
    grade VARCHAR(50),
    id_brigade INT,
    FOREIGN KEY (id_brigade) REFERENCES Brigade(id_brigade)
);

CREATE TABLE Vehicule (
    id_vehicule SERIAL PRIMARY KEY,
    immatriculation VARCHAR(20),
    id_type_engin INT,
    capacite INT,
    statut VARCHAR(50),
    km_compteur INT,
    id_caserne INT,
    id_brigade INT,
    latitude FLOAT,
    longitude FLOAT,
    FOREIGN KEY (id_caserne) REFERENCES Caserne(id_caserne),
    FOREIGN KEY (id_brigade) REFERENCES Brigade(id_brigade),
    FOREIGN KEY (id_type_engin) REFERENCES Type_engin(id_engin)
);

CREATE TABLE Intervention (
    id_intervention SERIAL PRIMARY KEY,
    rapport_chef TEXT,
    description TEXT,
    heure_debut TIMESTAMP,
    heure_fin TIMESTAMP,
    statut VARCHAR(50),
    id_incident INT,
    id_priorite INT,
    FOREIGN KEY (id_incident) REFERENCES Incident(id_incident),
    FOREIGN KEY (id_priorite) REFERENCES Priorite(id_priorite)
);

-- ============================================
-- TABLE DE LIAISON
-- ============================================

CREATE TABLE Vehicule_Intervention (
    id_vehicule INT,
    id_intervention INT,
    PRIMARY KEY (id_vehicule, id_intervention),
    FOREIGN KEY (id_vehicule) REFERENCES Vehicule(id_vehicule),
    FOREIGN KEY (id_intervention) REFERENCES Intervention(id_intervention)
);

-- ============================================
-- AJOUT CLÉ ÉTRANGÈRE CIRCULAIRE
-- (Brigade.chef_equipe -> Users.id_users)
-- ============================================

ALTER TABLE Brigade
ADD FOREIGN KEY (chef_equipe) REFERENCES Users(id_users);

-- ============================================
-- INDEX POUR OPTIMISATION
-- ============================================

CREATE INDEX idx_vehicule_caserne ON Vehicule(id_caserne);
CREATE INDEX idx_vehicule_brigade ON Vehicule(id_brigade);
CREATE INDEX idx_users_brigade ON Users(id_brigade);
CREATE INDEX idx_incident_type ON Incident(id_type_incident);
CREATE INDEX idx_intervention_incident ON Intervention(id_incident);
CREATE INDEX idx_intervention_priorite ON Intervention(id_priorite);

-- ============================================
-- INSERTION DES DONNÉES
-- ============================================

-- Casernes
INSERT INTO Caserne (nom_caserne, adresse, ville, code_postal, latitude, longitude) VALUES
('Caserne Lyon-Confluence', 'Lyon 2ème', 'Lyon', '69002', 45.74653546, 4.82520728),
('Caserne Lyon-Corneille', 'Lyon 3ème', 'Lyon', '69003', 45.76271578, 4.84360066),
('Caserne Lyon-Croix-Rousse', 'Lyon 4ème', 'Lyon', '69004', 45.78403610, 4.82105278),
('Caserne Lyon-Duchère', 'Lyon 9ème', 'Lyon', '69009', 45.79056586, 4.79771621),
('Caserne Lyon-Gerland', 'Lyon 7ème', 'Lyon', '69007', 45.73182606, 4.82849911),
('Caserne Lyon-Rochat', 'Lyon 7ème', 'Lyon', '69007', 45.74992751, 4.84814662);

-- Priorités
INSERT INTO Priorite (niveau_urgence, couleur) VALUES
('Critique', 'rouge'),
('Urgent', 'orange'),
('Normal', 'jaune'),
('Faible', 'vert'),
('Test', 'gris');

-- Types d'incident
INSERT INTO Type_incident (nom_type, code_sinistre) VALUES
('Secours à personnes', 'SAP'),
('Accident', 'AVP'),
('Incendies', 'INC'),
('Risques technologiques / matières dangereuses', 'TECH'),
('Sauvetages / assistance', 'SAUV'),
('Infrastructures', 'INFRA'),
('Environnement / météo', 'ENV'),
('Tests & fausses alerte', 'TEST');

-- Types d'engin
INSERT INTO Type_engin (nom) VALUES
('Véhicule de Secours et d''Assistance aux Victimes (VSAV)'),
('Véhicule Rapide Médicalisé (VRM)'),
('Fourgon Pompe-Tonne (FPT)'),
('Engin de Protection d''Atmosphère (EPA)'),
('Véhicule de Secours et de Reconnaissance (VSR)'),
('Véhicule Léger (VL)'),
('Camion-Citerne de Feu (CCF)');

-- Brigades (sans chef pour l'instant - référence circulaire)
INSERT INTO Brigade (nom_equipe, chef_equipe, id_caserne) VALUES
('Équipe Alpha', NULL, 1),
('Équipe Bravo', NULL, 1),
('Équipe Charlie', NULL, 2),
('Équipe Delta', NULL, 3),
('Équipe Belta', NULL, 4),
('Équipe Alta', NULL, 5),
('Équipe Vlta', NULL, 6);

-- Utilisateurs (pompiers)
INSERT INTO Users (matricule, nom, prenom, grade, id_brigade) VALUES
('MAT-2024-001', 'Dupont', 'Jean', 'Capitaine', 1),
('MAT-2024-002', 'Martin', 'Sophie', 'Lieutenant', 1),
('MAT-2024-003', 'Bernard', 'Pierre', 'Sergent', 1),
('MAT-2024-004', 'Petit', 'Marie', 'Caporal', 1),
('MAT-2024-005', 'Dubois', 'Luc', 'Capitaine', 2),
('MAT-2024-006', 'Moreau', 'Claire', 'Lieutenant', 2),
('MAT-2024-007', 'Laurent', 'Thomas', 'Capitaine', 3),
('MAT-2024-008', 'Simon', 'Emma', 'Sergent', 3),
('MAT-2024-009', 'Michel', 'Paul', 'Capitaine', 4),
('MAT-2024-010', 'Garcia', 'Laura', 'Lieutenant', 4),
('MAT-2024-011', 'Roux', 'Marc', 'Capitaine', 5),
('MAT-2024-012', 'Blanc', 'Julie', 'Capitaine', 6),
('MAT-2024-013', 'Noir', 'Antoine', 'Capitaine', 7);

-- Mise à jour des chefs d'équipe
UPDATE Brigade SET chef_equipe = 1 WHERE id_brigade = 1;
UPDATE Brigade SET chef_equipe = 5 WHERE id_brigade = 2;
UPDATE Brigade SET chef_equipe = 7 WHERE id_brigade = 3;
UPDATE Brigade SET chef_equipe = 9 WHERE id_brigade = 4;
UPDATE Brigade SET chef_equipe = 11 WHERE id_brigade = 5;
UPDATE Brigade SET chef_equipe = 12 WHERE id_brigade = 6;
UPDATE Brigade SET chef_equipe = 13 WHERE id_brigade = 7;

-- Véhicules (un par type dans chaque caserne)
INSERT INTO Vehicule (immatriculation, id_type_engin, capacite, statut, km_compteur, id_caserne, id_brigade, latitude, longitude) VALUES
-- CAS001 (id=1)
('VV-001-01', 1, 6, 'Disponible', 10000, 1, 1, 45.74653546, 4.82520728),
('VV-002-01', 2, 4, 'Disponible', 12000, 1, 1, 45.74653546, 4.82520728),
('VV-003-01', 3, 3, 'Disponible', 15000, 1, 2, 45.74653546, 4.82520728),
('VV-004-01', 4, 2, 'Disponible', 8000, 1, 2, 45.74653546, 4.82520728),
('VV-005-01', 5, 3, 'Disponible', 9000, 1, 1, 45.74653546, 4.82520728),
('VV-006-01', 6, 4, 'Disponible', 7000, 1, 2, 45.74653546, 4.82520728),
('VV-007-01', 7, 3, 'Disponible', 5000, 1, 1, 45.74653546, 4.82520728),
-- CAS002 (id=2)
('VV-001-02', 1, 6, 'Disponible', 10300, 2, 3, 45.76271578, 4.84360066),
('VV-002-02', 2, 4, 'Disponible', 9000, 2, 3, 45.76271578, 4.84360066),
('VV-003-02', 3, 3, 'Disponible', 14000, 2, 3, 45.76271578, 4.84360066),
('VV-004-02', 4, 2, 'Disponible', 6000, 2, 3, 45.76271578, 4.84360066),
('VV-005-02', 5, 3, 'Disponible', 11000, 2, 3, 45.76271578, 4.84360066),
('VV-006-02', 6, 4, 'Disponible', 5000, 2, 3, 45.76271578, 4.84360066),
('VV-007-02', 7, 3, 'Disponible', 4500, 2, 3, 45.76271578, 4.84360066),
-- CAS003 (id=3)
('VV-001-03', 1, 6, 'Disponible', 8700, 3, 4, 45.78403610, 4.82105278),
('VV-002-03', 2, 4, 'Disponible', 9200, 3, 4, 45.78403610, 4.82105278),
('VV-003-03', 3, 3, 'Disponible', 10200, 3, 4, 45.78403610, 4.82105278),
('VV-004-03', 4, 2, 'Disponible', 6500, 3, 4, 45.78403610, 4.82105278),
('VV-005-03', 5, 3, 'Disponible', 7300, 3, 4, 45.78403610, 4.82105278),
('VV-006-03', 6, 4, 'Disponible', 5400, 3, 4, 45.78403610, 4.82105278),
('VV-007-03', 7, 3, 'Disponible', 4800, 3, 4, 45.78403610, 4.82105278),
-- CAS004 (id=4)
('VV-001-04', 1, 6, 'Disponible', 11000, 4, 5, 45.79056586, 4.79771621),
('VV-002-04', 2, 4, 'Disponible', 7400, 4, 5, 45.79056586, 4.79771621),
('VV-003-04', 3, 3, 'Disponible', 9900, 4, 5, 45.79056586, 4.79771621),
('VV-004-04', 4, 2, 'Disponible', 4100, 4, 5, 45.79056586, 4.79771621),
('VV-005-04', 5, 3, 'Disponible', 8200, 4, 5, 45.79056586, 4.79771621),
('VV-006-04', 6, 4, 'Disponible', 5900, 4, 5, 45.79056586, 4.79771621),
('VV-007-04', 7, 3, 'Disponible', 5100, 4, 5, 45.79056586, 4.79771621),
-- CAS005 (id=5)
('VV-001-05', 1, 6, 'Disponible', 10500, 5, 6, 45.73182606, 4.82849911),
('VV-002-05', 2, 4, 'Disponible', 8700, 5, 6, 45.73182606, 4.82849911),
('VV-003-05', 3, 3, 'Disponible', 11100, 5, 6, 45.73182606, 4.82849911),
('VV-004-05', 4, 2, 'Disponible', 6200, 5, 6, 45.73182606, 4.82849911),
('VV-005-05', 5, 3, 'Disponible', 7100, 5, 6, 45.73182606, 4.82849911),
('VV-006-05', 6, 4, 'Disponible', 4900, 5, 6, 45.73182606, 4.82849911),
('VV-007-05', 7, 3, 'Disponible', 4600, 5, 6, 45.73182606, 4.82849911),
-- CAS006 (id=6)
('VV-001-06', 1, 6, 'Disponible', 9500, 6, 7, 45.74992751, 4.84814662),
('VV-002-06', 2, 4, 'Disponible', 8400, 6, 7, 45.74992751, 4.84814662),
('VV-003-06', 3, 3, 'Disponible', 10000, 6, 7, 45.74992751, 4.84814662),
('VV-004-06', 4, 2, 'Disponible', 5100, 6, 7, 45.74992751, 4.84814662),
('VV-005-06', 5, 3, 'Disponible', 7200, 6, 7, 45.74992751, 4.84814662),
('VV-006-06', 6, 4, 'Disponible', 5500, 6, 7, 45.74992751, 4.84814662),
('VV-007-06', 7, 3, 'Disponible', 4800, 6, 7, 45.74992751, 4.84814662);

-- Incidents
INSERT INTO Incident (description, adresse_sinistre, heure_appel, id_type_incident, statut, latitude, longitude) VALUES
('Feu dans un appartement au 3ème étage', '25 Rue Victor Hugo', '2024-01-15 14:30:00', 3, 'Terminé', 45.7580, 4.8320),
('Accident entre deux véhicules, personnes coincées', 'Carrefour Av. Jean Jaurès / Rue Garibaldi', '2024-01-15 16:45:00', 2, 'Terminé', 45.7520, 4.8450),
('Personne âgée tombée à domicile', '12 Rue Pasteur', '2024-01-16 09:15:00', 1, 'Terminé', 45.7700, 4.8100),
('Voiture en feu sur parking', 'Parking Centre Commercial Part-Dieu', '2024-01-16 11:30:00', 3, 'En cours', 45.7610, 4.8570),
('Odeur de gaz signalée par voisins', '8 Rue des Lilas', '2024-01-16 14:00:00', 4, 'En attente', 45.7680, 4.8400);

-- Interventions
INSERT INTO Intervention (rapport_chef, description, heure_debut, heure_fin, statut, id_incident, id_priorite) VALUES
('Feu maîtrisé en 45 minutes. Aucune victime.', 'Intervention incendie appartement', '2024-01-15 14:35:00', '2024-01-15 15:45:00', 'Terminé', 1, 2),
('Deux personnes désincarcérées et évacuées vers hôpital.', 'Désincarcération accident route', '2024-01-15 16:50:00', '2024-01-15 18:30:00', 'Terminé', 2, 2),
('Personne prise en charge, bilan effectué, transport hôpital.', 'Secours personne âgée', '2024-01-16 09:20:00', '2024-01-16 10:00:00', 'Terminé', 3, 3),
(NULL, 'Extinction feu véhicule', '2024-01-16 11:35:00', NULL, 'En cours', 4, 3),
(NULL, 'Vérification fuite gaz', NULL, NULL, 'En attente', 5, 4);

-- Liaison Véhicule-Intervention
INSERT INTO Vehicule_Intervention (id_vehicule, id_intervention) VALUES
(1, 1),
(2, 1),
(3, 1),
(4, 2),
(5, 2),
(2, 3),
(1, 4),
(5, 4),
(6, 5);

-- ============================================
-- REQUÊTES DE VÉRIFICATION
-- ============================================

-- 1. Compter les enregistrements par table
SELECT 'Caserne' AS table_name, COUNT(*) AS nb_enregistrements FROM Caserne
UNION ALL SELECT 'Brigade', COUNT(*) FROM Brigade
UNION ALL SELECT 'Users', COUNT(*) FROM Users
UNION ALL SELECT 'Vehicule', COUNT(*) FROM Vehicule
UNION ALL SELECT 'Type_engin', COUNT(*) FROM Type_engin
UNION ALL SELECT 'Priorite', COUNT(*) FROM Priorite
UNION ALL SELECT 'Type_incident', COUNT(*) FROM Type_incident
UNION ALL SELECT 'Incident', COUNT(*) FROM Incident
UNION ALL SELECT 'Intervention', COUNT(*) FROM Intervention
UNION ALL SELECT 'Vehicule_Intervention', COUNT(*) FROM Vehicule_Intervention;

-- 2. Liste des brigades avec leur caserne et chef d'équipe
SELECT 
    b.nom_equipe,
    c.nom_caserne,
    CONCAT(u.prenom, ' ', u.nom) AS chef_equipe,
    u.grade
FROM Brigade b
JOIN Caserne c ON b.id_caserne = c.id_caserne
LEFT JOIN Users u ON b.chef_equipe = u.id_users;

-- 3. Liste des véhicules avec leur affectation
SELECT 
    v.immatriculation,
    te.nom AS type_vehicule,
    v.statut,
    c.nom_caserne,
    b.nom_equipe
FROM Vehicule v
JOIN Type_engin te ON v.id_type_engin = te.id_engin
JOIN Caserne c ON v.id_caserne = c.id_caserne
JOIN Brigade b ON v.id_brigade = b.id_brigade;

-- 4. Liste des interventions avec détails
SELECT 
    i.id_intervention,
    inc.description AS incident,
    ti.nom_type AS type_incident,
    p.niveau_urgence AS priorite,
    i.statut,
    i.heure_debut,
    i.heure_fin
FROM Intervention i
JOIN Incident inc ON i.id_incident = inc.id_incident
JOIN Type_incident ti ON inc.id_type_incident = ti.id_type_incident
JOIN Priorite p ON i.id_priorite = p.id_priorite
ORDER BY i.heure_debut DESC;

-- 5. Véhicules engagés par intervention
SELECT 
    i.id_intervention,
    inc.description AS incident,
    GROUP_CONCAT(v.immatriculation SEPARATOR ', ') AS vehicules_engages
FROM Intervention i
JOIN Incident inc ON i.id_incident = inc.id_incident
JOIN Vehicule_Intervention vi ON i.id_intervention = vi.id_intervention
JOIN Vehicule v ON vi.id_vehicule = v.id_vehicule
GROUP BY i.id_intervention, inc.description;

-- 6. Effectifs par brigade
SELECT 
    b.nom_equipe,
    c.nom_caserne,
    COUNT(u.id_users) AS nb_pompiers
FROM Brigade b
JOIN Caserne c ON b.id_caserne = c.id_caserne
LEFT JOIN Users u ON b.id_brigade = u.id_brigade
GROUP BY b.id_brigade, b.nom_equipe, c.nom_caserne;

-- 7. Statistiques par type d'incident
SELECT 
    ti.nom_type,
    ti.code_sinistre,
    COUNT(inc.id_incident) AS nb_incidents
FROM Type_incident ti
LEFT JOIN Incident inc ON ti.id_type_incident = inc.id_type_incident
GROUP BY ti.id_type_incident, ti.nom_type, ti.code_sinistre
ORDER BY nb_incidents DESC;

-- 8. Véhicules disponibles par caserne
SELECT 
    c.nom_caserne,
    COUNT(CASE WHEN v.statut = 'Disponible' THEN 1 END) AS disponibles,
    COUNT(CASE WHEN v.statut = 'En intervention' THEN 1 END) AS en_intervention,
    COUNT(CASE WHEN v.statut = 'En maintenance' THEN 1 END) AS en_maintenance,
    COUNT(*) AS total
FROM Caserne c
LEFT JOIN Vehicule v ON c.id_caserne = v.id_caserne
GROUP BY c.id_caserne, c.nom_caserne;

-- 9. Historique d'un véhicule (interventions passées)
SELECT 
    v.immatriculation,
    i.id_intervention,
    inc.description,
    i.heure_debut,
    i.statut
FROM Vehicule v
JOIN Vehicule_Intervention vi ON v.id_vehicule = vi.id_vehicule
JOIN Intervention i ON vi.id_intervention = i.id_intervention
JOIN Incident inc ON i.id_incident = inc.id_incident
WHERE v.id_vehicule = 1
ORDER BY i.heure_debut DESC;

-- 10. Interventions en cours avec véhicules et équipes
SELECT 
    i.id_intervention,
    inc.adresse_sinistre,
    p.niveau_urgence,
    v.immatriculation,
    b.nom_equipe
FROM Intervention i
JOIN Incident inc ON i.id_incident = inc.id_incident
JOIN Priorite p ON i.id_priorite = p.id_priorite
JOIN Vehicule_Intervention vi ON i.id_intervention = vi.id_intervention
JOIN Vehicule v ON vi.id_vehicule = v.id_vehicule
JOIN Brigade b ON v.id_brigade = b.id_brigade
WHERE i.statut = 'En cours';