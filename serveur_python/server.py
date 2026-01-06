import time
import serial #py -m pip install pyserial
import threading
import requests
import os
from dotenv import load_dotenv
from pathlib import Path

env_path = Path(__file__).resolve().parent.parent / ".env"

load_dotenv(dotenv_path=env_path)

SERIALPORT                      = "COM4"   #Déclaration du périphérique USB (MicroBit)
BAUDRATE                        = 115200
API_URL                         = os.getenv("URL_API")
KEYCLOAK_URL                    = os.getenv('KEYCLOAK_URL')
KEYCLOAK_REALM                  = os.getenv('KEYCLOAK_REALM')
KEYCLOAK_SIMU_CLIENT_ID         = os.getenv("KEYCLOAK_SIMU_CLIENT_ID")
KEYCLOAK_SIMU_CLIENT_SECRET     = os.getenv("KEYCLOAK_SIMU_CLIENT_SECRET")
KEYCLOAK_API_LOGIN              = os.getenv("API_LOGIN")
KEYCLOAK_API_PASSWORD           = os.getenv("API_PASSWORD")
ACCESS_TOKEN                    = None

print("API_URL =", API_URL)  # debug temporaire

# --- UART ---
ser = serial.Serial()

def initUART():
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
    ser.write((msg + "\n").encode())
    print("UART envoyé:", msg)

def get_keycloak_token():
    url = f"{KEYCLOAK_URL}/realms/{KEYCLOAK_REALM}/protocol/openid-connect/token"

    data = {
        "grant_type": "password",
        "client_id": KEYCLOAK_SIMU_CLIENT_ID,
        "client_secret": KEYCLOAK_SIMU_CLIENT_SECRET,
        "username": KEYCLOAK_API_LOGIN,
        "password": KEYCLOAK_API_PASSWORD
    }

    response = requests.post(url, data=data, timeout=5)
    response.raise_for_status()

    token = response.json()["access_token"]
    return token

def get_token_cached():
    global ACCESS_TOKEN
    if ACCESS_TOKEN is None:
        ACCESS_TOKEN = get_keycloak_token()
    return ACCESS_TOKEN

    
def send_to_api(api_url, token, vehicle_id, latitude, longitude, timeout=5):
    payload = {
        "id": vehicle_id,
        "latitude": latitude,
        "longitude": longitude
    }

    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {token}"
    }

    try:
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

        vehicle_id = parts[0].strip()
        latitude = float(parts[1])
        longitude = float(parts[2])

        print(f"Analyse GPS: id={vehicle_id}, lat={latitude}, long={longitude}")
        
        return {
            "id": vehicle_id,
            "latitude": latitude,
            "longitude": longitude
        }

    except ValueError as e:
        print(f"Ligne GPS invalide: {line} ({e})")
        return None


def input_thread(): # pour le débug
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
                        token = get_token_cached()
                        send_to_api(API_URL, token, gps_data["id"], gps_data["latitude"], gps_data["longitude"])
                        
                    # Debug print
                    #if line:
                        #print(line)
            time.sleep(0.05)   #Pour éviter que le cpu est à 100% tout le temps

    except (KeyboardInterrupt, SystemExit):  #Traite le ctrl + c pour fermer correctement le serveur 
        exit()