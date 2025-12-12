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
    id_intervention INT PRIMARY KEY,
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

-- Casernes (nouvelles données)
INSERT INTO Caserne (id_caserne, nom_caserne, adresse, ville, code_postal, latitude, longitude) VALUES
('CAS001', 'Caserne Lyon-Confluence',      'Lyon 2ème',  'Lyon', '69002', 45.74653546, 4.82520728),
('CAS002', 'Caserne Lyon-Corneille',       'Lyon 3ème',  'Lyon', '69003', 45.76271578, 4.84360066),
('CAS003', 'Caserne Lyon-Croix-Rousse',    'Lyon 4ème',  'Lyon', '69004', 45.78403610, 4.82105278),
('CAS004', 'Caserne Lyon-Duchère',         'Lyon 9ème',  'Lyon', '69009', 45.79056586, 4.79771621),
('CAS005', 'Caserne Lyon-Gerland',         'Lyon 7ème',  'Lyon', '69007', 45.73182606, 4.82849911),
('CAS006', 'Caserne Lyon-Rochat',          'Lyon 7ème',  'Lyon', '69007', 45.74992751, 4.84814662);

-- Priorités
INSERT INTO Priorite (id_priorite, niveau_urgence, couleur) VALUES
('PRI000', 'Critique', 'rouge'),
('PRI001', 'Urgent', 'orange'),
('PRI002', 'Normal', 'jaune'),
('PRI003', 'Faible', 'vert');
('PRI009', 'Test', 'gris');

-- Types d'incident
INSERT INTO Type_incident (id_type_incident, nom_type, code_sinistre) VALUES
('TYP001', 'Secours à personnes', 'SAP'),
('TYP002', 'Accident', 'AVP'),
('TYP003', 'Incendies', 'INC'),
('TYP004', 'Risques technologiques / matières dangereuses', 'TECH'),
('TYP005', 'Sauvetages / assistance', 'SAUV'),
('TYP006', 'Infrastructures', 'INFRA'),
('TYP007', 'Environnement / météo', 'ENV'),
('TYP008', 'Tests & fausses alerte', 'TEST'),

-- Types d'engin
INSERT INTO Type_engin (id_engin, nom) VALUES
('ENG001', 'Véhicule de Secours et d''Assistance aux Victimes (VSAV)'),
('ENG002', 'Véhicule Rapide Médicalisé (VRM)'),
('ENG003', 'Fourgon Pompe-Tonne (FPT)'),
('ENG004', 'Engin de Protection d''Atmosphère (EPA)'),
('ENG005', 'Véhicule de Secours et de Reconnaissance (VSR)');
('ENG006', 'Véhicule Léger (VL)');
('ENG007', 'Camion-Citerne de Feu (CCF)');



-- Brigades (sans chef pour l'instant - référence circulaire)
INSERT INTO Brigade (id_brigade, nom_equipe, chef_equipe, id_caserne) VALUES
('BRI001', 'Équipe Alpha', NULL, 'CAS001'),
('BRI002', 'Équipe Bravo', NULL, 'CAS001'),
('BRI003', 'Équipe Charlie', NULL, 'CAS002'),
('BRI004', 'Équipe Delta', NULL, 'CAS003');
('BRI004', 'Équipe Belta', NULL, 'CAS004');
('BRI004', 'Équipe Alta', NULL, 'CAS005');
('BRI004', 'Équipe Vlta', NULL, 'CAS006');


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

-- Un véhicule par type dans chaque caserne
INSERT INTO Vehicule (id_vehicule, immatriculation, type_engin, capacite, statut, km_compteur, id_caserne, id_brigade, latitude, longitude) VALUES
-- CAS001
('VEH001', 'VV-001-01', 'ENG001', 6, 'Disponible', 10000, 'CAS001', 'BRI001', 45.74653546, 4.82520728),
('VEH002', 'VV-002-01', 'ENG002', 4, 'Disponible', 12000, 'CAS001', 'BRI001', 45.74653546, 4.82520728),
('VEH003', 'VV-003-01', 'ENG003', 3, 'Disponible', 15000, 'CAS001', 'BRI002', 45.74653546, 4.82520728),
('VEH004', 'VV-004-01', 'ENG004', 2, 'Disponible', 8000,  'CAS001', 'BRI002', 45.74653546, 4.82520728),
('VEH005', 'VV-005-01', 'ENG005', 3, 'Disponible', 9000,  'CAS001', 'BRI001', 45.74653546, 4.82520728),
('VEH006', 'VV-006-01', 'ENG006', 4, 'Disponible', 7000,  'CAS001', 'BRI002', 45.74653546, 4.82520728),
('VEH007', 'VV-007-01', 'ENG007', 3, 'Disponible', 5000,  'CAS001', 'BRI001', 45.74653546, 4.82520728),

-- CAS002
('VEH008', 'VV-001-02', 'ENG001', 6, 'Disponible', 10300, 'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH009', 'VV-002-02', 'ENG002', 4, 'Disponible', 9000,  'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH010', 'VV-003-02', 'ENG003', 3, 'Disponible', 14000, 'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH011', 'VV-004-02', 'ENG004', 2, 'Disponible', 6000,  'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH012', 'VV-005-02', 'ENG005', 3, 'Disponible', 11000, 'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH013', 'VV-006-02', 'ENG006', 4, 'Disponible', 5000,  'CAS002', 'BRI003', 45.76271578, 4.84360066),
('VEH014', 'VV-007-02', 'ENG007', 3, 'Disponible', 4500,  'CAS002', 'BRI003', 45.76271578, 4.84360066),

-- CAS003
('VEH015', 'VV-001-03', 'ENG001', 6, 'Disponible', 8700,  'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH016', 'VV-002-03', 'ENG002', 4, 'Disponible', 9200,  'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH017', 'VV-003-03', 'ENG003', 3, 'Disponible', 10200, 'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH018', 'VV-004-03', 'ENG004', 2, 'Disponible', 6500,  'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH019', 'VV-005-03', 'ENG005', 3, 'Disponible', 7300,  'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH020', 'VV-006-03', 'ENG006', 4, 'Disponible', 5400,  'CAS003', 'BRI004', 45.78403610, 4.82105278),
('VEH021', 'VV-007-03', 'ENG007', 3, 'Disponible', 4800,  'CAS003', 'BRI004', 45.78403610, 4.82105278),

-- CAS004
('VEH022', 'VV-001-04', 'ENG001', 6, 'Disponible', 11000, 'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH023', 'VV-002-04', 'ENG002', 4, 'Disponible', 7400,  'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH024', 'VV-003-04', 'ENG003', 3, 'Disponible', 9900,  'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH025', 'VV-004-04', 'ENG004', 2, 'Disponible', 4100,  'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH026', 'VV-005-04', 'ENG005', 3, 'Disponible', 8200,  'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH027', 'VV-006-04', 'ENG006', 4, 'Disponible', 5900,  'CAS004', 'BRI004', 45.79056586, 4.79771621),
('VEH028', 'VV-007-04', 'ENG007', 3, 'Disponible', 5100,  'CAS004', 'BRI004', 45.79056586, 4.79771621),

-- CAS005
('VEH029', 'VV-001-05', 'ENG001', 6, 'Disponible', 10500, 'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH030', 'VV-002-05', 'ENG002', 4, 'Disponible', 8700,  'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH031', 'VV-003-05', 'ENG003', 3, 'Disponible', 11100, 'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH032', 'VV-004-05', 'ENG004', 2, 'Disponible', 6200,  'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH033', 'VV-005-05', 'ENG005', 3, 'Disponible', 7100,  'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH034', 'VV-006-05', 'ENG006', 4, 'Disponible', 4900,  'CAS005', 'BRI004', 45.73182606, 4.82849911),
('VEH035', 'VV-007-05', 'ENG007', 3, 'Disponible', 4600,  'CAS005', 'BRI004', 45.73182606, 4.82849911),

-- CAS006
('VEH036', 'VV-001-06', 'ENG001', 6, 'Disponible', 9500,  'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH037', 'VV-002-06', 'ENG002', 4, 'Disponible', 8400,  'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH038', 'VV-003-06', 'ENG003', 3, 'Disponible', 10000, 'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH039', 'VV-004-06', 'ENG004', 2, 'Disponible', 5100,  'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH040', 'VV-005-06', 'ENG005', 3, 'Disponible', 7200,  'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH041', 'VV-006-06', 'ENG006', 4, 'Disponible', 5500,  'CAS006', 'BRI004', 45.74992751, 4.84814662),
('VEH042', 'VV-007-06', 'ENG007', 3, 'Disponible', 4800,  'CAS006', 'BRI004', 45.74992751, 4.84814662);


-- Incidents
INSERT INTO Incident (id_incident, description, adresse_sinistre, heure_appel, id_type_incident, statut, latitude, longitude) VALUES
('INC001', 'Feu dans un appartement au 3ème étage', '25 Rue Victor Hugo', '2024-01-15 14:30:00', 'TYP001', 'Terminé', 45.7580, 4.8320),
('INC002', 'Accident entre deux véhicules, personnes coincées', 'Carrefour Av. Jean Jaurès / Rue Garibaldi', '2024-01-15 16:45:00', 'TYP003', 'Terminé', 45.7520, 4.8450),
('INC003', 'Personne âgée tombée à domicile', '12 Rue Pasteur', '2024-01-16 09:15:00', 'TYP004', 'Terminé', 45.7700, 4.8100),
('INC004', 'Voiture en feu sur parking', 'Parking Centre Commercial Part-Dieu', '2024-01-16 11:30:00', 'TYP002', 'En cours', 45.7610, 4.8570),
('INC005', 'Odeur de gaz signalée par voisins', '8 Rue des Lilas', '2024-01-16 14:00:00', 'TYP006', 'En attente', 45.7680, 4.8400);

-- Interventions
INSERT INTO Intervention (id_intervention, rapport_chef, description, heure_debut, heure_fin, statut, id_incident, id_priorite) VALUES
(1, 'Feu maîtrisé en 45 minutes. Aucune victime.', 'Intervention incendie appartement', '2024-01-15 14:35:00', '2024-01-15 15:45:00', 'Terminé', 'INC001', 'PRI001'),
(2, 'Deux personnes désincarcérées et évacuées vers hôpital.', 'Désincarcération accident route', '2024-01-15 16:50:00', '2024-01-15 18:30:00', 'Terminé', 'INC002', 'PRI001'),
(3, 'Personne prise en charge, bilan effectué, transport hôpital.', 'Secours personne âgée', '2024-01-16 09:20:00', '2024-01-16 10:00:00', 'Terminé', 'INC003', 'PRI002'),
(4, NULL, 'Extinction feu véhicule', '2024-01-16 11:35:00', NULL, 'En cours', 'INC004', 'PRI002'),
(5, NULL, 'Vérification fuite gaz', NULL, NULL, 'En attente', 'INC005', 'PRI003');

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