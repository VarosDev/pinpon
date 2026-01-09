import time
import serial #py -m pip install pyserial
import threading
import requests
import os
from dotenv import load_dotenv
from pathlib import Path

env_path = Path(__file__).resolve().parent.parent / ".env"

load_dotenv(dotenv_path=env_path)

SERIALPORT                      = os.getenv("SERIAL_PORT", "COM4")   #Déclaration du périphérique USB (MicroBit)
BAUDRATE                        = 115200
API_URL                         = os.getenv("API_GPS")
ACCESS_TOKEN                    = None

KEYCLOAK_URL = os.getenv("KEYCLOAK_URL")

REALM = os.getenv("KEYCLOAK_REALM")

CLIENT_ID = os.getenv("KEYCLOAK_CLIENT_ID")

CLIENT_SECRET = os.getenv("KEYCLOAK_CLIENT_SECRET")

USERNAME_KEYCLOAK = os.getenv("KEYCLOAK_PYTHON_USER")

PASSWORD = os.getenv("KEYCLOAK_PYTHON_PASSWORD")


# --- UART ---
ser = serial.Serial()

def initUART():
    """
    Initialise la liaison série avec les paramètres définis
    """
    ser.port = SERIALPORT
    ser.baudrate = BAUDRATE
    ser.bytesize = serial.EIGHTBITS
    ser.parity = serial.PARITY_NONE
    ser.stopbits = serial.STOPBITS_ONE
    ser.timeout = None
    ser.xonxoff = False
    ser.rtscts = False
    ser.dsrdtr = False
    print('Initialisation du port série...')
    try:
        ser.open()
    except serial.SerialException:
        print(f"Port série {SERIALPORT} non disponible")
        exit()

def sendUARTMessage(msg):
    """Envoie un message sur la liaison série

    Args:
        msg (string): message à envoyer
    """
    ser.write((msg + "\n").encode())
    print("UART envoyé:", msg)

def get_keycloak_token():
    """Récupère un token d'accès depuis Keycloak pour l'envoi des coordonées GPS

    Returns:
        string : Token d'accès
    """
    global ACCESS_TOKEN

    token_url = f"{KEYCLOAK_URL}/realms/{REALM}/protocol/openid-connect/token"

    data = {
        "grant_type": "password",
        "client_id": CLIENT_ID,
        "username": USERNAME_KEYCLOAK,
        "password": PASSWORD,
        "client_secret": CLIENT_SECRET
    }

    response = requests.post(token_url, data=data, verify=False)
    response.raise_for_status()

    ACCESS_TOKEN = response.json()["access_token"]
    print("Token généré")

    return ACCESS_TOKEN
    
def send_to_api(api_url, id_vehicule, latitude, longitude, timeout=5):
    """Envoie les données à l'API pour mettre à jour la position des véhicules

    Args:
        api_url (string): URL de l'API à contacter
        id_vehicule (int): ID du véhicule en déplacement
        latitude (float): latitude du véhicule
        longitude (float): longitude du véhicule
        timeout (int, optional): Durée du timeout des requêtes en secondes. Defaults to 5.

    Returns:
        bool: True si succès, False sinon
    """
    global ACCESS_TOKEN

    if ACCESS_TOKEN is None:
        ACCESS_TOKEN = get_keycloak_token()

    payload = [{
        "id_vehicule": id_vehicule,
        "latitude": latitude,
        "longitude": longitude   
    }]

    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {ACCESS_TOKEN}"
    }

    try:
        response = requests.post(
            api_url,
            json=payload,
            headers=headers,
            timeout=timeout
        )

        if response.status_code == 401:
            print("Token invalide, régénération...")
            ACCESS_TOKEN = get_keycloak_token()
            headers["Authorization"] = f"Bearer {ACCESS_TOKEN}"

            response = requests.post(
                api_url,
                json=payload,
                headers=headers,
                timeout=timeout
            )

        response.raise_for_status()
        print("Données envoyées :", payload)
        return True

    except requests.exceptions.RequestException as e:
        print("Erreur API :", e)
        return False
    
def parse_gps_line(line: str):
    """
    Attend une ligne du type: id;lat;long
    Retourne un dict prêt pour l'API ou None si invalide
    """
    try:
        parts = line.split(";")
        if len(parts) != 3:
            raise ValueError("Format incorrect")

        id_vehicule = int(parts[0].strip())
        latitude = float(parts[1])
        longitude = float(parts[2])

        print(f"Analyse GPS: id_vehicule={id_vehicule}, lat={latitude}, long={longitude}")
        
        return {
            "id_vehicule": id_vehicule,
            "latitude": latitude,
            "longitude": longitude
        }

    except ValueError as e:
        print(f"Ligne GPS invalide: {line} ({e})")
        return None


def input_thread(): # pour le débug
    """Fonction pour envoyer un message en série pour debug
    """
    while True:
        msg = input("> ")   # prompt visible
        sendUARTMessage(msg)

# --- MAIN ---
if __name__ == '__main__':
    initUART()
    threading.Thread(target=input_thread, daemon=True).start()
    serial_buffer = ""
    print('Ctrl-C pour quitter.')

    try: #Essaye d'ouvrir la liaison série
        while ser.isOpen():
            if ser.inWaiting() > 0:
                data_bytes = ser.read(ser.inWaiting())
                serial_buffer += data_bytes.decode(errors='ignore')
                #print(serial_buffer)
                while '\n' in serial_buffer: #Attend d'avoir un \n pour considérer que la ligne est terminé
                    line, serial_buffer = serial_buffer.split('\n', 1)
                    line = line.strip()
                    
                    if not line:
                        continue
                    
                    print("Reçu via UART:", line)
                    gps_data = parse_gps_line(line)
                    if gps_data:
                        send_to_api(API_URL, gps_data["id_vehicule"], gps_data["latitude"], gps_data["longitude"])
                        
                    # Debug print
                    #if line:
                        #print(line)
            time.sleep(0.05)   #Pour éviter que le cpu est à 100% tout le temps

    except (KeyboardInterrupt, SystemExit):  #Traite le ctrl + c pour fermer correctement le serveur 
        exit()