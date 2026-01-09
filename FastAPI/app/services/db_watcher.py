
import asyncio
from sqlalchemy.orm import Session
from app.database import SessionLocal
from app.models.orm_models import Vehicule, Incident, Intervention
from app.websocket_manager import manager
import hashlib

class DatabaseWatcher:
    def __init__(self):
        self.running = False
        self.last_state_hash = None
        self.last_incidents_hash = None

    def get_vehicles_state_hash(self, db: Session) -> str:
        """
        Computes a hash of the current state of vehicles (id, lat, lon, statut).
        """
        vehicles = db.query(Vehicule).order_by(Vehicule.id_vehicule).all()
        state_string = ""
        for v in vehicles:
            # We care about position and status changes
            state_string += f"{v.id_vehicule}:{v.latitude}:{v.longitude}:{v.statut}|"
        
        return hashlib.md5(state_string.encode()).hexdigest()

    def get_incidents_state_hash(self, db: Session) -> str:
        """
        Computes a hash of the current state of incidents AND interventions.
        """
        incidents = db.query(Incident).order_by(Incident.id_incident).all()
        interventions = db.query(Intervention).order_by(Intervention.id_intervention).all()
        
        state_string = ""
        for i in incidents:
            # We care about new incidents and status changes
            state_string += f"INC:{i.id_incident}:{i.statut}|"
            
        for iv in interventions:
            # We also care about intervention status changes (En route, Sur lieux...)
            state_string += f"INT:{iv.id_intervention}:{iv.statut}|"
        
        return hashlib.md5(state_string.encode()).hexdigest()

    async def start_watcher_loop(self):
        self.running = True
        print("👀 Database Watcher started...")
        
        while self.running:
            try:
                # Use a new session for each check to ensure fresh data
                db = SessionLocal()
                try:
                    current_hash = self.get_vehicles_state_hash(db)
                    
                    if self.last_state_hash is None:
                        self.last_state_hash = current_hash
                    elif current_hash != self.last_state_hash:
                        # State changed!
                        print("🔄 Vehicle state change detected! Broadcasting update...")
                        await manager.broadcast({"type": "UPDATE_VEHICLES"})
                        self.last_state_hash = current_hash

                    # Check incidents
                    current_inc_hash = self.get_incidents_state_hash(db)
                    
                    if self.last_incidents_hash is None:
                        self.last_incidents_hash = current_inc_hash
                    elif current_inc_hash != self.last_incidents_hash:
                        # Incidents changed!
                        print("🚨 Incident state change detected! Broadcasting update...")
                        await manager.broadcast({"type": "UPDATE_INCIDENTS"})
                        self.last_incidents_hash = current_inc_hash
                        
                finally:
                    db.close()
                    
            except Exception as e:
                print(f"❌ Error in Database Watcher: {e}")
            
            # Reset wait time
            await asyncio.sleep(1)

    def stop(self):
        self.running = False

watcher = DatabaseWatcher()
