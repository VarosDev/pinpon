from fastapi import APIRouter

router = APIRouter(
    prefix="/api/vehicules",
    tags=["vehicules"]
)

@router.get("")
def get_vehicules():
    return [{"id": 1, "type": "VSAV", "status": "Disponible"}]
