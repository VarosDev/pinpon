"""
Module pour la gestion des interventions.
Contient les routes API pour créer, lire, mettre à jour et supprimer des interventions.
"""
import logging
from datetime import datetime
from typing import List

from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from sqlalchemy import text
from pydantic import BaseModel

from app.database import get_db
from app.auth import get_current_user, RoleChecker
from app.models.orm_models import Intervention
from app.models.schemas import InterventionSchema, InterventionUpdate

from fastapi import BackgroundTasks
from app.websocket_manager import manager

logger = logging.getLogger(__name__)
read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
router = APIRouter(
    prefix="/api/interventions",
    tags=["interventions"],
    dependencies=[Depends(get_current_user), read_access]
)

class InterventionCreate(BaseModel):
    """
    Schéma de création d'une intervention.
    Utilisé par le moteur de décision.
    """
    id_incident: int
    id_caserne: int
    vehicule_ids: List[int]
    score: float
    distance_km: float



@router.post("", status_code=status.HTTP_201_CREATED, dependencies=[write_access])
def create_intervention(data: InterventionCreate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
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
        description = (
            f"Intervention automatique - Caserne {data.id_caserne} "
            f"(distance: {data.distance_km:.2f} km, score: {data.score:.2f})"
        )

        result = db.execute(
            text("""
            INSERT INTO Intervention
            (rapport_chef, description, heure_debut, heure_fin, statut, id_incident, id_priorite)
            VALUES (NULL, :desc, :debut, NULL, 'En cours', :incident, :priorite)
            RETURNING id_intervention
            """),
            {
                "desc": description,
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
                text(
                    "INSERT INTO Vehicule_Intervention (id_vehicule, id_intervention) VALUES (:v, :i)"
                ),
                {"v": vehicule_id, "i": id_intervention}
            )

            # Mettre à jour le statut du véhicule
            db.execute(
                text("UPDATE Vehicule SET statut = 'En intervention' WHERE id_vehicule = :id"),
                {"id": vehicule_id}
            )

        # Mettre à jour le statut de l'incident de "En attente" à "En cours"
        # Une fois les véhicules assignés, l'incident passe en statut "En cours"
        update_result = db.execute(
            text("UPDATE Incident SET statut = 'En cours' WHERE id_incident = :id"),
            {"id": data.id_incident}
        )
        logger.info(f"Incident {data.id_incident} status updated to 'En cours' (rows affected: {update_result.rowcount})")

        # Commit de toutes les modifications
        db.commit()

        logger.info(f"Intervention {id_intervention} created successfully for incident {data.id_incident}")

        # Broadcast updates
        background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
        background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})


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
        raise HTTPException(
            status_code=500,
            detail=f"Erreur lors de la création de l'intervention: {str(e)}"
        ) from e

@router.get("", response_model=List[InterventionSchema])
def get_interventions(
    statut: str | None = None,
    id_incident: int | None = None,
    db: Session = Depends(get_db)
):
    """
    Récupère la liste des interventions, avec filtres optionnels sur le statut et l'incident.
    """
    query = db.query(Intervention)

    if statut:
        query = query.filter(Intervention.statut.ilike(f"%{statut}%"))
    if id_incident:
        query = query.filter(Intervention.id_incident == id_incident)

    return query.all()

@router.get("/{intervention_id}", response_model=InterventionSchema)
def get_intervention(intervention_id: int, db: Session = Depends(get_db)):
    """
    Récupère une intervention spécifique par son ID.
    """
    intervention = db.query(Intervention).filter(
        Intervention.id_intervention == intervention_id
    ).first()
    if not intervention:
        raise HTTPException(status_code=404, detail="Intervention non trouvée")
    return intervention

@router.put("/{intervention_id}", response_model=InterventionSchema, dependencies=[write_access])
def update_intervention(
    intervention_id: int,
    intervention_in: InterventionUpdate,
    background_tasks: BackgroundTasks,
    db: Session = Depends(get_db)
):
    """
    Met à jour une intervention existante.
    """
    intervention = db.query(Intervention).filter(
        Intervention.id_intervention == intervention_id
    ).first()
    if not intervention:
        raise HTTPException(status_code=404, detail="Intervention non trouvée")

    update_data = intervention_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(intervention, key, value)

    db.commit()
    db.refresh(intervention)
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    return intervention


@router.delete("/{intervention_id}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[write_access])
def delete_intervention(intervention_id: int, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    """
    Supprime une intervention.
    """
    intervention = db.query(Intervention).filter(
        Intervention.id_intervention == intervention_id
    ).first()
    if not intervention:
        raise HTTPException(status_code=404, detail="Intervention non trouvée")

    db.delete(intervention)
    db.commit()
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
