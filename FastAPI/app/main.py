from fastapi import FastAPI
from fastapi.responses import FileResponse
from app.routers import inventory, casernes, vehicules, brigades
from app.broker.rabbitmq import publish_to_rabbitmq

app = FastAPI()

app.include_router(inventory.router)
app.include_router(casernes.router)
app.include_router(vehicules.router)
app.include_router(brigades.router)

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
