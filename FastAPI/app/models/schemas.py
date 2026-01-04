from pydantic import BaseModel

class CaserneSchema(BaseModel):
    id_caserne: str
    nom_caserne: str | None = None
    adresse: str | None = None
    ville: str | None = None
    code_postal: str | None = None
    latitude: float | None = None
    longitude: float | None = None

    class Config:
        from_attributes = True # for Pydantic v2 which FastAPI recent versions use, or orm_mode for v1
