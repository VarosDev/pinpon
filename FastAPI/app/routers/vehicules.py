from fastapi import APIRouter, HTTPException, Depends, status
from sqlalchemy.orm import Session
from app.database import get_db
from app.models.orm_models import Vehicule
from app.models.schemas import VehiculeSchema, VehiculeUpdatePosition
from typing import List

router = APIRouter(
    prefix="/api/vehicules",
    tags=["vehicules"]
)

@router.get("", response_model=list[VehiculeSchema])
def get_vehicules(db: Session = Depends(get_db)):
    return db.query(Vehicule).all()

@router.post("/import", status_code=status.HTTP_200_OK)
def update_vehicules_positions(positions: List[VehiculeUpdatePosition], db: Session = Depends(get_db)):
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
    
    response = {"message": f"Positions updated for {processed_count} vehicles"}
    if errors:
        response["errors"] = errors
        
    return response
