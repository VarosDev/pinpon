from pydantic import BaseModel, Field, field_validator
from datetime import datetime
import re


def sanitize_text_input(value: str, max_length: int = 1000) -> str:
    """
    Sanitize text input to prevent injection attacks.
    - Strips leading/trailing whitespace
    - Limits length
    - Removes null bytes and control characters
    """
    if not value:
        return value
    # Remove null bytes and control characters (except newlines and tabs)
    value = re.sub(r'[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]', '', value)
    # Trim and limit length
    return value.strip()[:max_length]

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
    statut_intervention: str | None = None
    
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
    description: str = Field(..., min_length=3, max_length=2000)
    adresse_sinistre: str | None = Field(None, max_length=255)
    id_type_incident: int = Field(..., ge=1, le=100)

    @field_validator('description')
    @classmethod
    def sanitize_description(cls, v: str) -> str:
        """Sanitize description field"""
        return sanitize_text_input(v, max_length=2000)

    @field_validator('adresse_sinistre')
    @classmethod
    def sanitize_adresse(cls, v: str | None) -> str | None:
        """Sanitize address field"""
        if v is None:
            return v
        return sanitize_text_input(v, max_length=255)

    @field_validator('statut')
    @classmethod
    def validate_statut(cls, v: str | None) -> str | None:
        """Validate status is from allowed list"""
        if v is None:
            return v
        allowed_statuts = {"En attente", "En cours", "Terminé", "Annulé", "Nouveau"}
        if v not in allowed_statuts:
            raise ValueError(f"Statut invalide. Valeurs autorisées: {allowed_statuts}")
        return v


class IncidentUpdate(IncidentBase):
    @field_validator('description')
    @classmethod
    def sanitize_description(cls, v: str | None) -> str | None:
        """Sanitize description field"""
        if v is None:
            return v
        return sanitize_text_input(v, max_length=2000)

    @field_validator('adresse_sinistre')
    @classmethod
    def sanitize_adresse(cls, v: str | None) -> str | None:
        """Sanitize address field"""
        if v is None:
            return v
        return sanitize_text_input(v, max_length=255)

class IncidentSchema(IncidentBase):
    id_incident: int
    statut_intervention: str | None = None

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
