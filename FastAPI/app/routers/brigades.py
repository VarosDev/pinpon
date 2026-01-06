from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Brigade
from app.models.schemas import BrigadeSchema, BrigadeCreate, BrigadeUpdate
from typing import List
from app.auth import get_current_user

"""
APIRouter → créer un groupe de routes pour les brigades avec un préfixe commun /api/brigades
Donc toutes les routes définies ici commenceront par /api/brigades
tags=["brigades"] → catégoriser ces routes sous le tag "brigades" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""

router = APIRouter(
    prefix="/api/brigades",
    tags=["brigades"]
)

@router.get("", response_model=list[BrigadeSchema])
def get_brigades(
    nom_equipe: str | None = None,
    id_caserne: int | None = None,
    db: Session = Depends(get_db),
    current_user: dict = Depends(get_current_user)
):
    query = db.query(Brigade)
    
    if nom_equipe:
        query = query.filter(Brigade.nom_equipe.ilike(f"%{nom_equipe}%"))
    if id_caserne:
        query = query.filter(Brigade.id_caserne == id_caserne)
        
    return query.all()

@router.get("/{brigade_id}", response_model=BrigadeSchema)
def get_brigade(brigade_id: int, db: Session = Depends(get_db)):
    brigade = db.query(Brigade).filter(Brigade.id_brigade == brigade_id).first()
    if not brigade:
        raise HTTPException(status_code=404, detail="Brigade non trouvée")
    return brigade

@router.post("", response_model=BrigadeSchema, status_code=status.HTTP_201_CREATED)
def create_brigade(brigade_in: BrigadeCreate, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    new_brigade = Brigade(**brigade_in.model_dump())
    db.add(new_brigade)
    db.commit()
    db.refresh(new_brigade)
    return new_brigade

@router.put("/{brigade_id}", response_model=BrigadeSchema)
def update_brigade(brigade_id: int, brigade_in: BrigadeUpdate, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    brigade = db.query(Brigade).filter(Brigade.id_brigade == brigade_id).first()
    if not brigade:
        raise HTTPException(status_code=404, detail="Brigade non trouvée")
    
    update_data = brigade_in.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(brigade, key, value)
        
    db.commit()
    db.refresh(brigade)
    return brigade

@router.delete("/{brigade_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_brigade(brigade_id: int, db: Session = Depends(get_db), current_user: dict = Depends(get_current_user)):
    brigade = db.query(Brigade).filter(Brigade.id_brigade == brigade_id).first()
    if not brigade:
        raise HTTPException(status_code=404, detail="Brigade non trouvée")
    
    try:
        db.delete(brigade)
        db.commit()
    except Exception as e:
        db.rollback()
        # Check if it's an integrity error
        if "foreign key constraint" in str(e).lower() or "integrityerror" in str(type(e)).lower():
             raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Impossible de supprimer cette brigade car elle est liée à d'autres données (utilisateurs ou véhicules)."
            )
        raise e
    
    return None
