from sqlalchemy import Column, String, Float, Integer, DateTime
from app.database import Base

class Caserne(Base):
    __tablename__ = "caserne"

    id_caserne = Column(Integer, primary_key=True, index=True)
    nom_caserne = Column(String(100))
    adresse = Column(String(255))
    ville = Column(String(100))
    code_postal = Column(String(10))
    latitude = Column(Float)
    longitude = Column(Float)
    longitude = Column(Float)

class Vehicule(Base):
    __tablename__ = "vehicule"

    id_vehicule = Column(Integer, primary_key=True, index=True)
    immatriculation = Column(String(20))
    id_type_engin = Column(Integer)
    capacite = Column(Integer)
    statut = Column(String(50))
    km_compteur = Column(Integer)
    id_caserne = Column(Integer)
    id_brigade = Column(Integer)
    latitude = Column(Float)
    latitude = Column(Float)
    longitude = Column(Float)

class Brigade(Base):
    __tablename__ = "brigade"

    id_brigade = Column(Integer, primary_key=True, index=True)
    nom_equipe = Column(String(100))
    chef_equipe = Column(Integer, nullable=True)
    id_caserne = Column(Integer)

class Incident(Base):
    __tablename__ = "incident"

    id_incident = Column(Integer, primary_key=True, index=True)
    description = Column(String)
    adresse_sinistre = Column(String(255))
    heure_appel = Column(DateTime)
    id_type_incident = Column(Integer)
    statut = Column(String(50))
    latitude = Column(Float)
    longitude = Column(Float)

class VehiculeIntervention(Base):
    __tablename__ = "vehicule_intervention"

    id_vehicule = Column(Integer, primary_key=True)
    id_intervention = Column(Integer, primary_key=True)

class Intervention(Base):
    __tablename__ = "intervention"

    id_intervention = Column(Integer, primary_key=True, index=True)
    rapport_chef = Column(String)
    description = Column(String)
    heure_debut = Column(DateTime)
    heure_fin = Column(DateTime)
    statut = Column(String(50))
    id_incident = Column(Integer)
    id_priorite = Column(Integer)


