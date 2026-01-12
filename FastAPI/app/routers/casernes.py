from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Caserne
from app.models.schemas import CaserneSchema, CaserneCreate, CaserneUpdate
from app.auth import get_current_user, RoleChecker
from app.broker.rabbitmq import publish_to_rabbitmq

"""
APIRouter → créer un groupe de routes pour les casernes avec un préfixe commun /api/casernes
Donc toutes les routes définies ici commenceront par /api/casernes
tags=["casernes"] → catégoriser ces routes sous le tag "casernes" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""
read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
router = APIRouter(
    prefix="/api/casernes",
    tags=["casernes"],
    dependencies=[Depends(get_current_user), read_access]
)

@router.get("", response_model=list[CaserneSchema])
def get_casernes(
    nom: str | None = None,
    ville: str | None = None,
    code_postal: str | None = None,
    db: Session = Depends(get_db)
):
    query = db.query(Caserne)
    
    # Filtres dynamiques
    if nom:
        query = query.filter(Caserne.nom_caserne.ilike(f"%{nom}%"))
    if ville:
        query = query.filter(Caserne.ville.ilike(f"%{ville}%"))
    if code_postal:
        query = query.filter(Caserne.code_postal.like(f"{code_postal}%"))
        
    return query.all()

@router.get("/{caserne_id}", response_model=CaserneSchema)
def get_caserne(caserne_id: int, db: Session = Depends(get_db)):
    caserne = db.query(Caserne).filter(Caserne.id_caserne == caserne_id).first()
    if not caserne:
        raise HTTPException(status_code=404, detail="Caserne non trouvée")
    return caserne

@router.post("", response_model=CaserneSchema, status_code=status.HTTP_201_CREATED, dependencies=[write_access])
def create_caserne(caserne_in: CaserneCreate, db: Session = Depends(get_db)):
    new_caserne = Caserne(**caserne_in.model_dump())
    db.add(new_caserne)
    db.commit()
    db.refresh(new_caserne)
    return new_caserne

@router.put("/{caserne_id}", response_model=CaserneSchema, dependencies=[write_access])
def update_caserne(caserne_id: int, caserne_in: CaserneUpdate, db: Session = Depends(get_db)):
    caserne = db.query(Caserne).filter(Caserne.id_caserne == caserne_id).first()
    if not caserne:
        raise HTTPException(status_code=404, detail="Caserne non trouvée")
    
    # Mise à jour des champs (seulement ceux fournis)
    update_data = caserne_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(caserne, key, value)
        
    db.commit()
    db.refresh(caserne)
    return caserne

@router.delete("/{caserne_id}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[write_access])
def delete_caserne(caserne_id: int, db: Session = Depends(get_db)):
    caserne = db.query(Caserne).filter(Caserne.id_caserne == caserne_id).first()
    if not caserne:
        raise HTTPException(status_code=404, detail="Caserne non trouvée")
    
    db.delete(caserne)
    db.commit()
    return None
