-- ============================================
-- SCHEMA BASE DE DONNÉES - GESTION POMPIERS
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
    id_caserne VARCHAR(50) PRIMARY KEY,
    nom_caserne VARCHAR(100),
    adresse VARCHAR(255),
    ville VARCHAR(100),
    code_postal VARCHAR(10),
    latitude FLOAT,
    longitude FLOAT
);

CREATE TABLE Priorite (
    id_priorite VARCHAR(50) PRIMARY KEY,
    niveau_urgence VARCHAR(50),
    couleur VARCHAR(20)
);

CREATE TABLE Type_incident (
    id_type_incident VARCHAR(50) PRIMARY KEY,
    nom_type VARCHAR(100),
    code_sinistre VARCHAR(20)
);

CREATE TABLE Type_engin (
    id_engin VARCHAR(50) PRIMARY KEY,
    nom VARCHAR(100)
);

-- ============================================
-- TABLES AVEC DÉPENDANCES NIVEAU 1
-- ============================================

CREATE TABLE Brigade (
    id_brigade VARCHAR(50) PRIMARY KEY,
    nom_equipe VARCHAR(100),
    chef_equipe VARCHAR(50),
    id_caserne VARCHAR(50),
    FOREIGN KEY (id_caserne) REFERENCES Caserne(id_caserne)
);

CREATE TABLE Incident (
    id_incident VARCHAR(50) PRIMARY KEY,
    description TEXT,
    adresse_sinistre VARCHAR(255),
    heure_appel TIMESTAMP,
    id_type_incident VARCHAR(50),
    statut TEXT,
    latitude FLOAT,
    longitude FLOAT,
    FOREIGN KEY (id_type_incident) REFERENCES Type_incident(id_type_incident)
);

-- ============================================
-- TABLES AVEC DÉPENDANCES NIVEAU 2
-- ============================================

CREATE TABLE Users (
    id_users VARCHAR(50) PRIMARY KEY,
    matricule VARCHAR(50),
    nom VARCHAR(100),
    prenom VARCHAR(100),
    grade VARCHAR(50),
    id_brigade VARCHAR(50),
    FOREIGN KEY (id_brigade) REFERENCES Brigade(id_brigade)
);

CREATE TABLE Vehicule (
    id_vehicule VARCHAR(50) PRIMARY KEY,
    immatriculation VARCHAR(20),
    type_engin VARCHAR(50),
    capacite INT,
    statut TEXT,
    km_compteur INT,
    id_caserne VARCHAR(50),
    id_brigade VARCHAR(50),
    latitude FLOAT,
    longitude FLOAT,
    FOREIGN KEY (id_caserne) REFERENCES Caserne(id_caserne),
    FOREIGN KEY (id_brigade) REFERENCES Brigade(id_brigade),
    FOREIGN KEY (type_engin) REFERENCES Type_engin(id_engin)
);

CREATE TABLE Intervention (
    id_intervention VARCHAR(50) PRIMARY KEY,
    rapport_chef TEXT,
    description TEXT,
    heure_debut TIMESTAMP,
    heure_fin TIMESTAMP,
    statut TEXT,
    id_incident VARCHAR(50),
    id_priorite VARCHAR(50),
    FOREIGN KEY (id_incident) REFERENCES Incident(id_incident),
    FOREIGN KEY (id_priorite) REFERENCES Priorite(id_priorite)
);

-- ============================================
-- TABLE DE LIAISON
-- ============================================

CREATE TABLE Vehicule_Intervention (
    id_vehicule VARCHAR(50),
    id_intervention VARCHAR(50),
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
-- SCRIPT DE TEST - DONNÉES D'EXEMPLE
-- Base de données Gestion Pompiers
-- ============================================

-- ============================================
-- INSERTION DES DONNÉES
-- ============================================

-- Casernes
INSERT INTO Caserne (id_caserne, nom_caserne, adresse, ville, code_postal, latitude, longitude) VALUES
('CAS001', 'Caserne Centre-Ville', '15 Rue des Pompiers', 'Lyon', '69001', 45.7640, 4.8357),
('CAS002', 'Caserne Nord', '42 Avenue du Nord', 'Lyon', '69004', 45.7800, 4.8200),
('CAS003', 'Caserne Est', '8 Boulevard de l''Est', 'Villeurbanne', '69100', 45.7676, 4.8799);

-- Priorités
INSERT INTO Priorite (id_priorite, niveau_urgence, couleur) VALUES
('PRI001', 'Critique', 'rouge'),
('PRI002', 'Urgent', 'orange'),
('PRI003', 'Normal', 'jaune'),
('PRI004', 'Faible', 'vert');

-- Types d'incident
INSERT INTO Type_incident (id_type_incident, nom_type, code_sinistre) VALUES

('TYP001', 'Incendie habitation', 'INC-HAB'),
('TYP002', 'Incendie véhicule', 'INC-VEH'),
('TYP003', 'Accident de la route', 'ACC-RTE'),
('TYP004', 'Secours à personne', 'SEC-PER'),
('TYP005', 'Inondation', 'INO-001'),
('TYP006', 'Fuite de gaz', 'FUI-GAZ');

-- Types d'engin
INSERT INTO Type_engin (id_engin, nom, code, capacite, specialite, description) VALUES

-- MÉDICAL
('ENG001', 'Véhicule de Secours et d''Assistance aux Victimes', 'VSAV', 5, 'Médical',
 'Ambulance légère destinée aux interventions médicales et secours à personnes. Interventions médicales urgentes, accidents routiers, premiers secours, transport vers hôpital.'),

('ENG002', 'Véhicule Rapide Médicalisé', 'VRM', 5, 'Médical',
 'Véhicule rapide de support pour interventions légères : ascenseur bloqué, animal agressif, assistance non vitale. Complément du VSAV pour interventions secondaires.'),

-- INCENDIE
('ENG003', 'Fourgon Pompe-Tonne', 'FPT', 8, 'Incendie',
 'Camion incendie principal équipé pour la lutte contre le feu et interventions structurelles. Extinctions incendies, sauvetage structurel, interventions eau/mousse.'),


-- SPÉCIALISÉS
('ENG004', 'Engin de Protection d''Atmosphère', 'EPA', 5, 'Gaz/Chimie',
 'Véhicule spécialisé pour interventions avec produits dangereux, fuites de gaz, matières toxiques. Atmosphères polluées CBRN, décontamination, détection de menaces.'),

('ENG005', 'Véhicule de Secours et de Reconnaissance', 'VSR', 4, 'Reconnaissance',
 '4x4 léger et polyvalent pour reconnaissances préalables et accès difficiles. Sauvetage en zone difficile (forêt, montagne), interventions terrain difficile.'),

-- LÉGER
('ENG006', 'Véhicule Léger', 'VL', 5, 'Léger',
 'Fourgonnette polyvalente pour interventions mineures et transport. Assistance personnes sans danger, ouverture porte, animal en difficulté, nid de guêpes.'),

('ENG008', 'Camion-Citerne de Feu', 'CCF', 5, 'Gros débit',
 'Gros camion-citerne avec grande réserve d''eau pour la lutte incendie massive. Sinistres majeurs, incendies d''immeubles, fourniture d''eau aux autres FPT.'),



-- Brigades (sans chef pour l'instant - référence circulaire)
INSERT INTO Brigade (id_brigade, nom_equipe, chef_equipe, id_caserne) VALUES
('BRI001', 'Équipe Alpha', NULL, 'CAS001'),
('BRI002', 'Équipe Bravo', NULL, 'CAS001'),
('BRI003', 'Équipe Charlie', NULL, 'CAS002'),
('BRI004', 'Équipe Delta', NULL, 'CAS003');

-- Utilisateurs (pompiers)
INSERT INTO Users (id_users, matricule, nom, prenom, grade, id_brigade) VALUES
('USR001', 'MAT-2024-001', 'Dupont', 'Jean', 'Capitaine', 'BRI001'),
('USR002', 'MAT-2024-002', 'Martin', 'Sophie', 'Lieutenant', 'BRI001'),
('USR003', 'MAT-2024-003', 'Bernard', 'Pierre', 'Sergent', 'BRI001'),
('USR004', 'MAT-2024-004', 'Petit', 'Marie', 'Caporal', 'BRI001'),
('USR005', 'MAT-2024-005', 'Dubois', 'Luc', 'Capitaine', 'BRI002'),
('USR006', 'MAT-2024-006', 'Moreau', 'Claire', 'Lieutenant', 'BRI002'),
('USR007', 'MAT-2024-007', 'Laurent', 'Thomas', 'Capitaine', 'BRI003'),
('USR008', 'MAT-2024-008', 'Simon', 'Emma', 'Sergent', 'BRI003'),
('USR009', 'MAT-2024-009', 'Michel', 'Paul', 'Capitaine', 'BRI004'),
('USR010', 'MAT-2024-010', 'Garcia', 'Laura', 'Lieutenant', 'BRI004');

-- Mise à jour des chefs d'équipe
UPDATE Brigade SET chef_equipe = 'USR001' WHERE id_brigade = 'BRI001';
UPDATE Brigade SET chef_equipe = 'USR005' WHERE id_brigade = 'BRI002';
UPDATE Brigade SET chef_equipe = 'USR007' WHERE id_brigade = 'BRI003';
UPDATE Brigade SET chef_equipe = 'USR009' WHERE id_brigade = 'BRI004';

-- Véhicules
INSERT INTO Vehicule (id_vehicule, immatriculation, type_engin, capacite, statut, km_compteur, id_caserne, id_brigade, latitude, longitude) VALUES
('VEH001', 'AB-123-CD', 'ENG001', 6, 'Disponible', 45230, 'CAS001', 'BRI001', 45.7640, 4.8357),
('VEH002', 'EF-456-GH', 'ENG002', 4, 'Disponible', 32100, 'CAS001', 'BRI001', 45.7640, 4.8357),
('VEH003', 'IJ-789-KL', 'ENG003', 2, 'En maintenance', 67500, 'CAS001', 'BRI002', 45.7640, 4.8357),
('VEH004', 'MN-012-OP', 'ENG001', 6, 'Disponible', 28900, 'CAS002', 'BRI003', 45.7800, 4.8200),
('VEH005', 'QR-345-ST', 'ENG002', 4, 'En intervention', 51200, 'CAS002', 'BRI003', 45.7750, 4.8500),
('VEH006', 'UV-678-WX', 'ENG004', 4, 'Disponible', 18700, 'CAS003', 'BRI004', 45.7676, 4.8799),
('VEH007', 'YZ-901-AB', 'ENG005', 2, 'Disponible', 92300, 'CAS003', 'BRI004', 45.7676, 4.8799);

-- Incidents
INSERT INTO Incident (id_incident, description, adresse_sinistre, heure_appel, id_type_incident, statut, latitude, longitude) VALUES
('INC001', 'Feu dans un appartement au 3ème étage', '25 Rue Victor Hugo', '2024-01-15 14:30:00', 'TYP001', 'Terminé', 45.7580, 4.8320),
('INC002', 'Accident entre deux véhicules, personnes coincées', 'Carrefour Av. Jean Jaurès / Rue Garibaldi', '2024-01-15 16:45:00', 'TYP003', 'Terminé', 45.7520, 4.8450),
('INC003', 'Personne âgée tombée à domicile', '12 Rue Pasteur', '2024-01-16 09:15:00', 'TYP004', 'Terminé', 45.7700, 4.8100),
('INC004', 'Voiture en feu sur parking', 'Parking Centre Commercial Part-Dieu', '2024-01-16 11:30:00', 'TYP002', 'En cours', 45.7610, 4.8570),
('INC005', 'Odeur de gaz signalée par voisins', '8 Rue des Lilas', '2024-01-16 14:00:00', 'TYP006', 'En attente', 45.7680, 4.8400);

-- Interventions
INSERT INTO Intervention (id_intervention, rapport_chef, description, heure_debut, heure_fin, statut, id_incident, id_priorite) VALUES
('INT001', 'Feu maîtrisé en 45 minutes. Aucune victime.', 'Intervention incendie appartement', '2024-01-15 14:35:00', '2024-01-15 15:45:00', 'Terminé', 'INC001', 'PRI001'),
('INT002', 'Deux personnes désincarcérées et évacuées vers hôpital.', 'Désincarcération accident route', '2024-01-15 16:50:00', '2024-01-15 18:30:00', 'Terminé', 'INC002', 'PRI001'),
('INT003', 'Personne prise en charge, bilan effectué, transport hôpital.', 'Secours personne âgée', '2024-01-16 09:20:00', '2024-01-16 10:00:00', 'Terminé', 'INC003', 'PRI002'),
('INT004', NULL, 'Extinction feu véhicule', '2024-01-16 11:35:00', NULL, 'En cours', 'INC004', 'PRI002'),
('INT005', NULL, 'Vérification fuite gaz', NULL, NULL, 'En attente', 'INC005', 'PRI003');

-- Liaison Véhicule-Intervention
INSERT INTO Vehicule_Intervention (id_vehicule, id_intervention) VALUES
('VEH001', 'INT001'),
('VEH002', 'INT001'),
('VEH003', 'INT001'),
('VEH004', 'INT002'),
('VEH005', 'INT002'),
('VEH002', 'INT003'),
('VEH001', 'INT004'),
('VEH005', 'INT004'),
('VEH006', 'INT005');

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
JOIN Type_engin te ON v.type_engin = te.id_engin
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
    STRING_AGG(v.immatriculation, ', ') AS vehicules_engages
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
WHERE v.id_vehicule = 'VEH001'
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