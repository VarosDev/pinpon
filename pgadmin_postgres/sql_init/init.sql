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