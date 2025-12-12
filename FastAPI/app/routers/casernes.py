from fastapi import APIRouter

router = APIRouter(
    prefix="/api/casernes",
    tags=["casernes"]
)

@router.get("")
def get_casernes():
    return [{"id": 1, "nom": "Caserne Centrale", "ville": "Paris"}]
