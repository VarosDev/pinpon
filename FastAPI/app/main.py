from fastapi import FastAPI
from fastapi.responses import FileResponse
from app.routers import inventory, casernes, vehicules, brigades, interventions, incidents

app = FastAPI()

app.include_router(inventory.router) 
# permet d'inclure les routes du module inventory.py dans l'application FastAPI
# Chaque route définie dans inventory.router sera accessible via l'application principale.
# on fait app.include_router(inventory.router) car dans inventory.py, on a défini un APIRouter nommé router.
app.include_router(casernes.router)
app.include_router(vehicules.router)
app.include_router(brigades.router)
app.include_router(interventions.router)
app.include_router(incidents.router)

@app.get("/", summary="Page d'accueil", description="Renvoie un message de bienvenue")
def root():
    return {"message": "Hello World"}

@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return FileResponse("app/static/favicon.ico")