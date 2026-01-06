from pydantic import BaseModel
from datetime import datetime

# Base schema with common attributes
class CaserneBase(BaseModel):
    nom_caserne: str | None = None
    adresse: str | None = None
    ville: str | None = None
    code_postal: str | None = None
    latitude: float | None = None
    longitude: float | None = None

# Schema for creating a new Caserne (no ID, it's auto-generated)
class CaserneCreate(CaserneBase):
    pass

# Schema for updating a Caserne (all fields optional in base)
class CaserneUpdate(CaserneBase):
    pass

# Schema for reading a Caserne (includes ID)
class CaserneSchema(CaserneBase):
    id_caserne: int

    class Config:
        from_attributes = True # → permet de convertir un objet SQLAlchemy directement en Pydantic # for Pydantic v2

class VehiculeUpdatePosition(BaseModel):
    id_vehicule: int
    latitude: float
    longitude: float

class VehiculeBase(BaseModel):
    immatriculation: str | None = None
    id_type_engin: int | None = None
    capacite: int | None = None
    statut: str | None = None
    km_compteur: int | None = None
    id_caserne: int | None = None
    id_brigade: int | None = None
    latitude: float | None = None
    longitude: float | None = None

class VehiculeCreate(VehiculeBase):
    pass

class VehiculeUpdate(VehiculeBase):
    pass

class VehiculeSchema(VehiculeBase):
    id_vehicule: int
    
    class Config:
        from_attributes = True # → permet de convertir un objet SQLAlchemy directement en Pydantic

class BrigadeBase(BaseModel):
    nom_equipe: str | None = None
    chef_equipe: int | None = None
    id_caserne: int | None = None

class BrigadeCreate(BrigadeBase):
    pass

class BrigadeUpdate(BrigadeBase):
    pass

class BrigadeSchema(BrigadeBase):
    id_brigade: int

    class Config:
        from_attributes = True # → permet de convertir un objet SQLAlchemy directement en Pydantic

class IncidentBase(BaseModel):
    description: str | None = None
    adresse_sinistre: str | None = None
    heure_appel: datetime | None = None
    id_type_incident: int | None = None
    statut: str | None = None
    latitude: float | None = None
    longitude: float | None = None

class IncidentCreate(IncidentBase):
    description: str  # obligatoire
    id_type_incident: int

    # @validator("statut")
    # def statut_valide(cls, v):
    #     if v not in {"EN_COURS", "TERMINE"}:
    #         raise ValueError("Statut invalide")
    #     return v


class IncidentUpdate(IncidentBase):
    pass

class IncidentSchema(IncidentBase):
    id_incident: int

    class Config:
        from_attributes = True # → permet de convertir un objet SQLAlchemy directement en Pydantic

class VehiculeInterventionBase(BaseModel):
    id_vehicule: int
    id_intervention: int

class VehiculeInterventionCreate(VehiculeInterventionBase):
    pass

class VehiculeInterventionSchema(VehiculeInterventionBase):
    class Config:
        from_attributes = True

class InterventionBase(BaseModel):
    rapport_chef: str | None = None
    description: str | None = None
    heure_debut: datetime | None = None
    heure_fin: datetime | None = None
    statut: str | None = None
    id_incident: int | None = None
    id_priorite: int | None = None

class InterventionUpdate(InterventionBase):
    pass

class InterventionSchema(InterventionBase):
    id_intervention: int

    class Config:
        from_attributes = True
