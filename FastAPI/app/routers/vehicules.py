from fastapi import APIRouter, HTTPException, Depends, status, BackgroundTasks
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Vehicule
from app.models.schemas import VehiculeSchema, VehiculeUpdatePosition, VehiculeCreate, VehiculeUpdate
from typing import List
from app.auth import get_current_user, RoleChecker
from app.websocket_manager import manager

"""
APIRouter → créer un groupe de routes pour les vehicules avec un préfixe commun /api/vehicules
Donc toutes les routes définies ici commenceront par /api/vehicules
tags=["vehicules"] → catégoriser ces routes sous le tag "vehicules" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""
read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
router = APIRouter(
    prefix="/api/vehicules",
    tags=["vehicules"],
    dependencies=[Depends(get_current_user), read_access]
)

@router.get("", response_model=list[VehiculeSchema])
def get_vehicules(
    immatriculation: str | None = None,
    statut: str | None = None,
    id_brigade: int | None = None,
    id_caserne: int | None = None,
    id_type_engin: int | None = None,
    capacite: int | None = None,
    db: Session = Depends(get_db)
):
    from app.models.orm_models import Vehicule, VehiculeIntervention, Intervention
    
    # Query vehicles with filters
    query = db.query(Vehicule)
    
    if immatriculation:
        query = query.filter(Vehicule.immatriculation.ilike(f"%{immatriculation}%"))
    if id_type_engin:
        query = query.filter(Vehicule.id_type_engin == id_type_engin)
    if capacite:
        query = query.filter(Vehicule.capacite >= capacite) # Filtrer par capacité min
    if statut:
         query = query.filter(Vehicule.statut.ilike(f"%{statut}%"))
    if id_caserne:
        query = query.filter(Vehicule.id_caserne == id_caserne)
    if id_brigade:
        query = query.filter(Vehicule.id_brigade == id_brigade)
        
    results = query.all()

    # Query active intervention statuses separately to avoid duplicates from history
    active_statuses = db.query(VehiculeIntervention.id_vehicule, Intervention.statut)\
        .join(Intervention, VehiculeIntervention.id_intervention == Intervention.id_intervention)\
        .filter(Intervention.statut != 'Terminé')\
        .all()
    
    status_map = {v_id: status for v_id, status in active_statuses}
    
    vehicules_list = []
    for veh in results:
        v_data = VehiculeSchema.model_validate(veh)
        # Assign intervention status if exists in map
        v_data.statut_intervention = status_map.get(veh.id_vehicule)
        vehicules_list.append(v_data)
        
    return vehicules_list

@router.get("/{vehicule_id}", response_model=VehiculeSchema)
def get_vehicule(vehicule_id: int, db: Session = Depends(get_db)):
    vehicule = db.query(Vehicule).filter(Vehicule.id_vehicule == vehicule_id).first()
    if not vehicule:
        raise HTTPException(status_code=404, detail="Vehicule non trouvé")
    return vehicule

@router.post("", response_model=VehiculeSchema, status_code=status.HTTP_201_CREATED, dependencies=[write_access])
def create_vehicule(vehicule_in: VehiculeCreate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    new_vehicule = Vehicule(**vehicule_in.model_dump())
    db.add(new_vehicule)
    db.commit()
    db.refresh(new_vehicule)
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})
    return new_vehicule

@router.put("/{vehicule_id}", response_model=VehiculeSchema, dependencies=[write_access])
def update_vehicule(vehicule_id: int, vehicule_in: VehiculeUpdate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    vehicule = db.query(Vehicule).filter(Vehicule.id_vehicule == vehicule_id).first()
    if not vehicule:
        raise HTTPException(status_code=404, detail="Vehicule non trouvé")
    
    update_data = vehicule_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(vehicule, key, value)
        
    db.commit()
    db.refresh(vehicule)
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})
    return vehicule

@router.delete("/{vehicule_id}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[write_access])
def delete_vehicule(vehicule_id: int, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    vehicule = db.query(Vehicule).filter(Vehicule.id_vehicule == vehicule_id).first()
    if not vehicule:
        raise HTTPException(status_code=404, detail="Vehicule non trouvé")
    
    from app.utils import safe_delete_entity
    safe_delete_entity(
        db,
        vehicule,
        "Impossible de supprimer ce véhicule car il est lié à d'autres données (interventions)."
    )
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})
    return None

@router.post("/import", status_code=status.HTTP_200_OK, dependencies=[write_access])
def update_vehicules_positions(positions: List[VehiculeUpdatePosition], background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    processed_count = 0
    errors = []
    
    for item in positions:
        # Check if exists
        vehicle = db.query(Vehicule).filter(Vehicule.id_vehicule == item.id_vehicule).first()
        
        if not vehicle:
             errors.append(f"Véhicule {item.id_vehicule} n'existe pas")
             continue
            
        vehicle.latitude = item.latitude
        vehicle.longitude = item.longitude
        processed_count += 1
            
    db.commit()
    
    if processed_count > 0:
        background_tasks.add_task(manager.broadcast, {"type": "UPDATE_VEHICLES"})

    response = {"message": f"Positions updated for {processed_count} vehicles"}
    if errors:
        response["errors"] = errors
        
    return response
