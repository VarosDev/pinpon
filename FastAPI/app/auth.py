import os
from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from keycloak import KeycloakOpenID
from dotenv import load_dotenv

load_dotenv()

# Configuration Keycloak via variables d'environnement
# Le frontend utilise VITE_KEYCLOAK_URL, on attend KEYCLOAK_URL côté backend
KEYCLOAK_URL = os.getenv("KEYCLOAK_URL", "https://51.91.76.231/")
KEYCLOAK_REALM = os.getenv("KEYCLOAK_REALM", "pinpon")
KEYCLOAK_CLIENT_ID = os.getenv("KEYCLOAK_CLIENT_ID", "pinpon_frontend")
KEYCLOAK_CLIENT_SECRET = os.getenv("KEYCLOAK_CLIENT_SECRET", "") # Optionnel si public

# Configuration de KeycloakOpenID
keycloak_openid = KeycloakOpenID(
    server_url=KEYCLOAK_URL,
    client_id=KEYCLOAK_CLIENT_ID,
    realm_name=KEYCLOAK_REALM,
    client_secret_key=KEYCLOAK_CLIENT_SECRET,
    verify=False
)

# Schéma OAuth2 pour Swagger UI
oauth2_scheme = OAuth2PasswordBearer(
    tokenUrl=f"{KEYCLOAK_URL}/realms/{KEYCLOAK_REALM}/protocol/openid-connect/token"
)

def get_current_user(token: str = Depends(oauth2_scheme)):
    """
    Vérifie le token JWT via Keycloak et retourne les infos utilisateur.
    """
    try:
        # Validation via l'endpoint userinfo de Keycloak (plus simple et évite les problèmes de lib JWT locales)
        user_info = keycloak_openid.userinfo(token)
        return user_info
        
    except Exception as e:
        # debug print
        print(f"Auth error: {e}")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token invalide ou expiré",
            headers={"WWW-Authenticate": "Bearer"},
        )
