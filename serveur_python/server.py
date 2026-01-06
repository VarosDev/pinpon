import time
import serial #py -m pip install pyserial
import threading
import requests
import os



SERIALPORT     = "COM4"   #Déclaration du périphérique USB (MicroBit)
BAUDRATE       = 115200
API_URL        = os.getenv("URL_API")
#API_KEY        = os.getenv("API_KEY")


# --- UART ---
ser = serial.Serial()

#Initialisation de la liason série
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

#Fonction pour envoyer les messages en série
def sendUARTMessage(msg):
    ser.write((msg + "\n").encode())
    print("UART envoyé:", msg)
    
def send_to_api(api_url, api_key, vehicle_id, latitude, longitude, timeout=5):
    payload = {
        "id": vehicle_id,
        "latitude": latitude,
        "longitude": longitude
    }

    headers = {
        "Content-Type": "application/json",
        #"Authorization": f"Bearer {api_key}"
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
                    if line:
                        print(line)
            time.sleep(0.05)   #Pour éviter que le cpu est à 100% tout le temps

    except (KeyboardInterrupt, SystemExit):  #Traite le ctrl + c pour fermer correctement le serveur 
        exit()