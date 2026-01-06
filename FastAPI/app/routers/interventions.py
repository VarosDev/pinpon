from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from sqlalchemy import text
from app.database import get_db
from app.auth import get_current_user
from pydantic import BaseModel
from typing import List
from datetime import datetime

"""
APIRouter → créer un groupe de routes pour les interventions avec un préfixe commun /api/interventions
Donc toutes les routes définies ici commenceront par /api/interventions
tags=["interventions"] → catégoriser ces routes sous le tag "interventions" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""

router = APIRouter(
    prefix="/api/interventions",
    tags=["interventions"]
)

class InterventionCreate(BaseModel):
    id_incident: int
    id_caserne: int
    vehicule_ids: List[int]
    score: float
    distance_km: float

@router.post("", status_code=status.HTTP_201_CREATED)
def create_intervention(data: InterventionCreate, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    """
    Crée une intervention depuis le Decision Engine:
    1. Crée l'enregistrement Intervention
    2. Lie les véhicules via Vehicule_Intervention
    3. Met à jour les statuts des véhicules
    """
    try:
        # Récupérer la priorité de l'incident (si Intervention existe déjà)
        priority_result = db.execute(
            text("SELECT id_priorite FROM Intervention WHERE id_incident = :id"),
            {"id": data.id_incident}
        ).scalar()

        priority_id = priority_result if priority_result else 3  # Default: Normal

        # Créer l'enregistrement Intervention
        result = db.execute(
            text("""
            INSERT INTO Intervention
            (rapport_chef, description, heure_debut, heure_fin, statut, id_incident, id_priorite)
            VALUES (NULL, :desc, :debut, NULL, 'En cours', :incident, :priorite)
            RETURNING id_intervention
            """),
            {
                "desc": f"Intervention automatique - Caserne {data.id_caserne} (distance: {data.distance_km:.2f} km, score: {data.score:.2f})",
                "debut": datetime.now(),
                "incident": data.id_incident,
                "priorite": priority_id
            }
        )

        id_intervention = result.scalar()

        # Lier les véhicules et mettre à jour leurs statuts
        for vehicule_id in data.vehicule_ids:
            # Créer la liaison Vehicule_Intervention
            db.execute(
                text("INSERT INTO Vehicule_Intervention (id_vehicule, id_intervention) VALUES (:v, :i)"),
                {"v": vehicule_id, "i": id_intervention}
            )

            # Mettre à jour le statut du véhicule
            db.execute(
                text("UPDATE Vehicule SET statut = 'En intervention' WHERE id_vehicule = :id"),
                {"id": vehicule_id}
            )

        # Commit de toutes les modifications
        db.commit()

        return {
            "id_intervention": id_intervention,
            "id_incident": data.id_incident,
            "id_caserne": data.id_caserne,
            "vehicules_assignes": data.vehicule_ids,
            "score": data.score,
            "distance_km": data.distance_km,
            "message": "Intervention créée avec succès"
        }

    except Exception as e:
        db.rollback()
        raise HTTPException(status_code=500, detail=f"Erreur lors de la création de l'intervention: {str(e)}")
