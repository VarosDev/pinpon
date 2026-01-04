from fastapi import APIRouter, HTTPException, Depends
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Caserne
from app.models.schemas import CaserneSchema

router = APIRouter(
    prefix="/api/casernes",
    tags=["casernes"]
)

@router.get("", response_model=list[CaserneSchema])
def get_casernes(nom: str | None = None, db: Session = Depends(get_db)):
    query = db.query(Caserne)
    if nom:
        query = query.filter(Caserne.nom_caserne.ilike(f"%{nom}%"))
    return query.all()

@router.get("/{caserne_id}", response_model=CaserneSchema)
def get_caserne(caserne_id: int, db: Session = Depends(get_db)):
    caserne = db.query(Caserne).filter(Caserne.id_caserne == caserne_id).first()
    if not caserne:
        raise HTTPException(status_code=404, detail="Caserne non trouvée")
    return caserne


