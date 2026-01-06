from fastapi import APIRouter
from app.models.base_model import InventoryItem, InventoryStatus
from fastapi import Depends
from app.auth import get_current_user

router = APIRouter(
    prefix="/inventory",
    tags=["inventory"]
)

@router.post(
    "",
    summary="Ajouter un élément à l'inventaire",
    description="Crée un nouvel élément dans l'inventaire des casernes",
    response_model=InventoryItem
)
def create_inventory_item(item: InventoryItem, current_user: dict = Depends(get_current_user)):
    print(type(item))
    print(f"Received inventory item: {item}")
    return {"status": "Inventory updated"}

@router.get(
    "/{item_name}",
    summary="Obtenir le statut d'un élément",
    description="Renvoie les détails d'un élément de l'inventaire via son nom",
    response_model=InventoryStatus
)
def get_inventory_status(item_name: str, current_user: dict = Depends(get_current_user)):
    dict_item = {"item_name": item_name, "item_id": 2, "quantity": 10}
    print(f"Inventory item details: {dict_item}")
    return dict_item
