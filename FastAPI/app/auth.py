import os
from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from keycloak import KeycloakOpenID
from dotenv import load_dotenv
from jose import jwt

load_dotenv()

# Configuration Keycloak via variables d'environnement
# Le frontend utilise VITE_KEYCLOAK_URL, on attend KEYCLOAK_URL côté backend
KEYCLOAK_URL = os.getenv("KEYCLOAK_URL", "https://51.91.76.231/")
KEYCLOAK_REALM = os.getenv("KEYCLOAK_REALM", "pinpon")
KEYCLOAK_CLIENT_ID = os.getenv("KEYCLOAK_CLIENT_ID", "pinpon_backend")
KEYCLOAK_CLIENT_SECRET = os.getenv("KEYCLOAK_CLIENT_SECRET", "68fz7dlLdyxzRX7n2od1E60UjjapCgja") # Optionnel si public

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
    try:
        # Récupération de la clé publique (format PEM header/footer ajoutés automatiquement par la lib ou manuellement si besoin)
        # keycloak_openid.public_key() retourne la clé publique du realm
        public_key = "-----BEGIN PUBLIC KEY-----\n" + keycloak_openid.public_key() + "\n-----END PUBLIC KEY-----"
        
        options = {
            "verify_aud": False,
            "verify_signature": True,
            "exp": True
        }
        
        # Décodage direct avec python-jose
        token_info = jwt.decode(
            token,
            public_key,
            algorithms=["RS256"],
            options=options
        )
        # Debug: Afficher tout le contenu du token pour comprendre où sont les rôles
        #print(f"DEBUG Token Content: {token_info}")
        return token_info
        
    except Exception as e:
        print(f"Auth error: {e}")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token invalide ou expiré",
            headers={"WWW-Authenticate": "Bearer"},
        )

class RoleChecker:
    def __init__(self, allowed_roles: list[str]):
        self.allowed_roles = set(allowed_roles)

    def __call__(self, user: dict = Depends(get_current_user)):
        user_roles = set()

        # Realm roles
        realm_access = user.get("realm_access", {})
        user_roles.update(realm_access.get("roles", []))

        # Client roles
        resource_access = user.get("resource_access", {})
        for client_access in resource_access.values():
            user_roles.update(client_access.get("roles", []))

        if user_roles & self.allowed_roles:
            return user

        print(
            f"403 Forbidden | Expected roles: {self.allowed_roles} | "
            f"User roles: {user_roles}"
        )

        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Accès interdit"
        )
