from fastapi import APIRouter, HTTPException, Depends, status, BackgroundTasks
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Incident
from app.models.schemas import IncidentSchema, IncidentCreate, IncidentUpdate
from app.auth import get_current_user, RoleChecker
from app.broker.rabbitmq import publish_to_rabbitmq
from app.websocket_manager import manager

"""
APIRouter → créer un groupe de routes pour les incidents avec un préfixe commun /api/incidents
Donc toutes les routes définies ici commenceront par /api/incidents
tags=["incidents"] → catégoriser ces routes sous le tag "incidents" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""

read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
# admin_access = Depends(RoleChecker(["admin"]))

router = APIRouter(
    prefix="/api/incidents",
    tags=["incidents"],
    dependencies=[Depends(get_current_user), read_access]
)

"""
response_model=list[IncidentSchema] → La réponse de cette route doit être une liste d’objets IncidentSchema, validée et sérialisée selon ce schéma.
Pourquoi une liste ? Parce que cette route renvoie potentiellement plusieurs incidents depuis la base de données
from app.models.schemas import IncidentSchema, IncidentCreate, IncidentUpdate → Importer les schémas Pydantic pour la validation et la sérialisation des données des incidents
FastAPI attend une liste d’objets qui respectent IncidentSchema
Chaque élément sera validé et filtré par Pydantic :
- Seuls les champs définis dans IncidentSchema seront retournés
- Les champs de la DB non présents dans le schema seront supprimés automatiquement
Grâce à response_model :
- Swagger sait exactement quoi afficher
- La doc est auto-générée
- Les types sont clairs
"""
from app.models.orm_models import Incident, Intervention

# ...

@router.get("", response_model=list[IncidentSchema])
def get_incidents(
    statut: str | None = None,
    id_type_incident: int | None = None,
    db: Session = Depends(get_db)
):
    """
    Récupère la liste des incidents avec le statut de l'intervention associée.
    """
    query = db.query(Incident, Intervention.statut.label("statut_intervention")) \
        .outerjoin(Intervention, Incident.id_incident == Intervention.id_incident)
    
    # Filtres dynamiques
    if statut:
        query = query.filter(Incident.statut == statut)
    if id_type_incident:
        query = query.filter(Incident.id_type_incident == id_type_incident)
        
    results = query.all()
    
    # Mapping manuel pour inclure le champ statut_intervention
    incidents_list = []
    for inc, stat_inter in results:
        # On crée une copie des données de l'incident
        inc_data = IncidentSchema.model_validate(inc)
        # On ajoute le statut de l'intervention
        inc_data.statut_intervention = stat_inter
        incidents_list.append(inc_data)

    return incidents_list

@router.get("/{incident_id}", response_model=IncidentSchema)
def get_incident(incident_id: int, db: Session = Depends(get_db)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    return incident

@router.post("", response_model=IncidentSchema, status_code=status.HTTP_201_CREATED, dependencies=[write_access])
def create_incident(incident_in: IncidentCreate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    new_incident = Incident(**incident_in.model_dump())
    db.add(new_incident)
    db.commit()
    db.refresh(new_incident)

    print("✅ Nouvel incident créé avec succès:")

    # for key, value in new_incident.__dict__.items():
    #     print(f" - {key}: {value}")
    
    # ---- Publication RabbitMQ ----
    try:
        event = {"new_event": "true", "id_incident": new_incident.id_incident}
        publish_to_rabbitmq(event)
        print("📤 Message publié vers RabbitMQ avec succès.")
    except Exception as e:
        # Rollback si publication échoue
        db.delete(new_incident)
        db.commit()
        print(f"❌ Échec de la publication vers RabbitMQ: {e}")
        raise HTTPException(
            status_code=503,
            detail=f"Impossible de publier le message vers RabbitMQ : {e}"
        )

    # Broadcast update
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    return new_incident


@router.put("/{incident_id}", response_model=IncidentSchema, dependencies=[write_access])
def update_incident(incident_id: int, incident_in: IncidentUpdate, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    
    # Mise à jour des champs (seulement ceux fournis)
    update_data = incident_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(incident, key, value)
        
    db.commit()
    db.refresh(incident)
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    return incident

@router.delete("/{incident_id}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[write_access])
def delete_incident(incident_id: int, background_tasks: BackgroundTasks, db: Session = Depends(get_db)):
    incident = db.query(Incident).filter(Incident.id_incident == incident_id).first()
    if not incident:
        raise HTTPException(status_code=404, detail="Incident non trouvé")
    
    db.delete(incident)
    db.commit()
    
    background_tasks.add_task(manager.broadcast, {"type": "UPDATE_INCIDENTS"})
    return None
