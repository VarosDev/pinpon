from fastapi import FastAPI
from fastapi.responses import FileResponse
from app.models.base_model import InventoryItem, InventoryStatus
from app.broker.rabbitmq import publish_to_rabbitmq

app = FastAPI()

@app.get("/", summary="Page d'accueil", description="Renvoie un message de bienvenue")
def root():
    return {"message": "Hello World"}

@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return FileResponse("app/static/favicon.ico")

@app.post("/test-publish")
def test_publish():
    event = {
        "type": "intervention_update",
        "id": 1,
        "statut": "en cours"
    }
    publish_to_rabbitmq(event)
    return {"status": "sent"}

@app.get("/bonjour")
def test():
    response = bonjour()
    return {"response": response}