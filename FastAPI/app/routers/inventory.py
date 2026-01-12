from fastapi import APIRouter
from app.models.base_model import InventoryItem, InventoryStatus
from app.auth import get_current_user, RoleChecker
from fastapi import Depends
from app.auth import get_current_user

"""
APIRouter → créer un groupe de routes pour les inventory avec un préfixe commun /api/inventory
Donc toutes les routes définies ici commenceront par /api/inventory
tags=["inventory"] → catégoriser ces routes sous le tag "inventory" pour la documentation automatique Swagger
La variable router sera ensuite incluse dans l'application principale FastAPI dans main.py
"""
read_access = Depends(RoleChecker(["api:read", "api:write"]))
write_access = Depends(RoleChecker(["api:write"]))
router = APIRouter(
    prefix="/inventory",
    tags=["inventory"],
    dependencies=[Depends(get_current_user), read_access]
)

@router.post(
    "",
    summary="Ajouter un élément à l'inventaire",
    description="Crée un nouvel élément dans l'inventaire des casernes",
    response_model=InventoryItem,
    dependencies=[write_access]
)
def create_inventory_item(item: InventoryItem):
    print(type(item))
    print(f"Received inventory item: {item}")
    return {"status": "Inventory updated"}

@router.get(
    "/{item_name}",
    summary="Obtenir le statut d'un élément",
    description="Renvoie les détails d'un élément de l'inventaire via son nom",
    response_model=InventoryStatus
)
def get_inventory_status(item_name: str):
    dict_item = {"item_name": item_name, "item_id": 2, "quantity": 10}
    print(f"Inventory item details: {dict_item}")
    return dict_item
