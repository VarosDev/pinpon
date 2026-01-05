from sqlalchemy import Column, String, Float, Integer
from app.database import Base

class Caserne(Base):
    __tablename__ = "caserne"

    id_caserne = Column(Integer, primary_key=True, index=True)
    nom_caserne = Column(String(100))
    adresse = Column(String(255))
    ville = Column(String(100))
    code_postal = Column(String(10))
    latitude = Column(Float)
    longitude = Column(Float)
