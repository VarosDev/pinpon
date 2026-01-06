from fastapi import FastAPI
from fastapi.responses import FileResponse
<<<<<<< HEAD
from app.routers import inventory, casernes, vehicules, brigades, interventions, incidents, vehicule_interventions
from app.broker.rabbitmq import publish_to_rabbitmq
=======
from app.routers import inventory, casernes, vehicules, brigades, interventions, incidents
>>>>>>> b879266b81a6bf14bd95e2dbbfcb713b9a17e058

app = FastAPI()

app.include_router(inventory.router)
app.include_router(casernes.router)
app.include_router(vehicules.router)
app.include_router(brigades.router)
app.include_router(interventions.router)
app.include_router(incidents.router)
app.include_router(vehicule_interventions.router)

@app.get("/", summary="Page d'accueil", description="Renvoie un message de bienvenue")
def root():
    return {"message": "Hello World"}

@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return FileResponse("app/static/favicon.ico")