import time
import serial #py -m pip install pyserial
import threading
import requests
import os



HOST           = "192.168.122.101"  #IP du serveur ou les connexions vont être autorisé
UDP_PORT       = 10000
SERIALPORT     = "COM3"   #Déclaration du périphérique USB (MicroBit)
BAUDRATE       = 115200
API_URL        = os.getenv("URL_API")
API_KEY        = os.getenv("API_KEY")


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
    
def sendToAPI(id, latitude, longitude):
    
    payload = {
    "id": id,
    "latitude": latitude,
    "longitude": longitude
}

    
    try:
        response = requests.post(API_URL, json=payload, timeout=5)
        if response.status_code == 200:
            print("✔️ Données envoyées à l'API :", payload)
        else:
            print(f"Erreur API [{response.status_code}]: {response.text}")

    except Exception as e:
        print(f"Impossible d'envoyer à l'API: {e}")
    
    
def input_thread():
    while True:
        msg = input()   # attends que tu tapes un message dans le terminal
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