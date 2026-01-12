from fastapi import FastAPI, Depends
from fastapi.responses import FileResponse
from fastapi.middleware.cors import CORSMiddleware
from app.routers import inventory, casernes, vehicules, brigades, interventions, incidents, vehicule_interventions
from app.broker.rabbitmq import publish_to_rabbitmq
from app.auth import KEYCLOAK_CLIENT_ID, KEYCLOAK_REALM, get_current_user, RoleChecker
import os
from app.websocket_manager import manager
from fastapi import WebSocket
from app.services.db_watcher import watcher
import asyncio

app = FastAPI(
    swagger_ui_init_oauth={
        "clientId": KEYCLOAK_CLIENT_ID,
        "appName": "PinPon API",
        "realm": KEYCLOAK_REALM,
        "usePkceWithAuthorizationCodeGrant": True
    }
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://localhost:3000", "http://127.0.0.1:5173", "http://127.0.0.1:3000"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


app.include_router(inventory.router) 
# permet d'inclure les routes du module inventory.py dans l'application FastAPI
# Chaque route définie dans inventory.router sera accessible via l'application principale.
# on fait app.include_router(inventory.router) car dans inventory.py, on a défini un APIRouter nommé router.
app.include_router(casernes.router)
app.include_router(vehicules.router)
app.include_router(brigades.router)
app.include_router(interventions.router)
app.include_router(incidents.router)
app.include_router(vehicule_interventions.router)

@app.websocket("/ws")
async def websocket_endpoint(websocket: WebSocket):
    await manager.connect(websocket)
    try:
        while True:
            # Keep connection alive, maybe wait for messages if needed
            # For now just a simple echo or heartbeat could be done, 
            # but usually we just wait for disconnection.
            await websocket.receive_text()
    except Exception:
        manager.disconnect(websocket)

@app.get("/", summary="Page d'accueil", description="Renvoie un message de bienvenue")
def root():
    return {"message": "Hello World"}

@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return FileResponse("app/static/favicon.ico")

@app.on_event("startup")
async def startup_event():
    asyncio.create_task(watcher.start_watcher_loop())

@app.on_event("shutdown")
def shutdown_event():
    watcher.stop()


@app.get("/secu-test/", dependencies=[Depends(RoleChecker(["api:write"]))])
def secu_test():
    return {"message": "Acces autorisé !"}