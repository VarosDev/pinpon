from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Incident
from app.models.schemas import IncidentSchema, IncidentCreate, IncidentUpdate
from app.auth import get_current_user, RoleChecker
from app.broker.rabbitmq import publish_to_rabbitmq

router = APIRouter(
    prefix="/api/incidents",
    tags=["incidents"],
    dependencies=[Depends(get_current_user)]
)

@router.get("", response_model=list[IncidentSchema])
def get_incidents(
    statut: str | None = None,
    id_type_incident: int | None = None,
    db: Session = Depends(get_db)
):
    query = db.query(Incident)
    
    # Filtres dynamiques
    if statut:
        query = query.filter(Incident.statut == statut)
    if id_type_incident:
        query = query.filter(Incident.id_type_incident == id_type_incident)
        
    return query.all()

@router.get("/{incident_id}", response_model=IncidentSchema)
def get_incident(incident_id: int, db: Session = Depends(get_db)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    return incident

@router.post("", response_model=IncidentSchema, status_code=status.HTTP_201_CREATED, dependencies=[Depends(RoleChecker(["api:write", "admin"]))])
def create_incident(incident_in: IncidentCreate, db: Session = Depends(get_db)):
    new_incident = Incident(**incident_in.model_dump())
    db.add(new_incident)
    db.commit()
    db.refresh(new_incident)
    id_incident = new_incident.id_incident
    event = {
        "new_event": "true",
        "id_incident": id_incident
    }

    try:
        publish_to_rabbitmq(event)

    except Exception as e:
        # Log côté serveur
        print("Erreur RabbitMQ :", e)

        # Réponse HTTP claire
        raise HTTPException(
            status_code=503,
            detail="Impossible de publier le message vers RabbitMQ"
        )
    return new_incident

@router.put("/{incident_id}", response_model=IncidentSchema)
def update_incident(incident_id: int, incident_in: IncidentUpdate, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    
    # Mise à jour des champs (seulement ceux fournis)
    update_data = incident_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(incident, key, value)
        
    db.commit()
    db.refresh(incident)
    return incident

@router.delete("/{incident_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_incident(incident_id: int, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    
    db.delete(incident)
    db.commit()
    return None
