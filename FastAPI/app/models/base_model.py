from pydantic import BaseModel, Field


# -----------------------------
# Modèles Pydantic
# -----------------------------
class InventoryItem(BaseModel):
    name: str = Field(..., example="Chaise") # ... signifie obligatoire, example pour la doc Swagger
    quantity: int = Field(..., example=10)
    location: str = Field(None, example="Casernes A") # None signifie optionnel

class InventoryStatus(BaseModel):
    item_name: str = Field(..., example="Chaise")
    item_id: int = Field(..., example=1)
    quantity: int = Field(..., example=10)