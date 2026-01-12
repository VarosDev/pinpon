from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import VehiculeIntervention
from app.models.schemas import VehiculeInterventionSchema, VehiculeInterventionCreate
from app.auth import get_current_user, RoleChecker

from fastapi import BackgroundTasks
from app.websocket_manager import manager
from sqlalchemy import text

read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
router = APIRouter(
    prefix="/api/vehicule-interventions",
    tags=["vehicule-interventions"],
    dependencies=[Depends(get_current_user), read_access]
)

@router.get("", response_model=list[VehiculeInterventionSchema])
def get_vehicule_interventions(
    id_vehicule: int | None = None,
    id_intervention: int | None = None,
    db: Session = Depends(get_db)
):
    query = db.query(VehiculeIntervention)
    
    if id_vehicule:
        query = query.filter(VehiculeIntervention.id_vehicule == id_vehicule)
    if id_intervention:
        query = query.filter(VehiculeIntervention.id_intervention == id_intervention)
        
    return query.all()




@router.post("", response_model=VehiculeInterventionSchema, status_code=status.HTTP_201_CREATED, dependencies=[write_access])
def create_vehicule_intervention(link_in: VehiculeInterventionCreate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    # Vérifier doublons
    existing = db.query(VehiculeIntervention).filter(
        VehiculeIntervention.id_vehicule == link_in.id_vehicule,
        VehiculeIntervention.id_intervention == link_in.id_intervention
    ).first()
    
    if existing:
        raise HTTPException(status_code=409, detail="Le véhicule est déjà engagé sur cette intervention")

    new_link = VehiculeIntervention(**link_in.model_dump())
    db.add(new_link)
    
    # Mettre à jour le statut du véhicule
    db.execute(
        text("UPDATE Vehicule SET statut = 'En intervention' WHERE id_vehicule = :id"),
        {"id": link_in.id_vehicule}
    )
    
    db.commit()
    db.refresh(new_link)
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    
    return new_link

<<<<<<< HEAD
@router.delete("/{id_vehicule}/{id_intervention}", status_code=status.HTTP_204_NO_CONTENT)
def delete_vehicule_intervention(id_vehicule: int, id_intervention: int, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
=======
@router.delete("/{id_vehicule}/{id_intervention}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[write_access])
def delete_vehicule_intervention(id_vehicule: int, id_intervention: int, db: Session = Depends(get_db)):
>>>>>>> feature/droits-acces-api-keycloak
    link = db.query(VehiculeIntervention).filter(
        VehiculeIntervention.id_vehicule == id_vehicule,
        VehiculeIntervention.id_intervention == id_intervention
    ).first()
    
    if not link:
        raise HTTPException(status_code=404, detail="Association non trouvée")
    
    db.delete(link)
    
    # Mettre à jour le statut du véhicule vers Disponible
    db.execute(
        text("UPDATE Vehicule SET statut = 'Disponible' WHERE id_vehicule = :id"),
        {"id": id_vehicule}
    )
    
    db.commit()
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    
    return None
