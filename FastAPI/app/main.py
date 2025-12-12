from fastapi import FastAPI
from fastapi.responses import FileResponse
from app.models.base_model import InventoryItem, InventoryStatus

app = FastAPI()

@app.get("/", summary="Page d'accueil", description="Renvoie un message de bienvenue")
def root():
    return {"message": "Hello World"}

@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return FileResponse("app/static/favicon.ico")

@app.post(
    "/inventory",
    summary="Ajouter un élément à l'inventaire",
    description="Crée un nouvel élément dans l'inventaire des casernes",
    response_model=InventoryItem
)
def create_inventory_item(item: InventoryItem):
    print(type(item))
    print(f"Received inventory item: {item}")
    return {"status": "Inventory updated"}

@app.get(
    "/inventory/{item_name}",
    summary="Obtenir le statut d'un élément",
    description="Renvoie les détails d'un élément de l'inventaire via son nom",
    response_model=InventoryStatus
)
def get_inventory_status(item_name: str):
    dict_item = {"item_name": item_name, "item_id": 2, "quantity": 10}
    print(f"Inventory item details: {dict_item}")
    return dict_item
