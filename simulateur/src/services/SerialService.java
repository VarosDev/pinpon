package services;

import com.fazecast.jSerialComm.SerialPort;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class SerialService {
    private SerialPort serialPort;
    private OutputStream outputStream;
    private final String portDescriptor;

    public SerialService(String portDescriptor) {
        this.portDescriptor = portDescriptor;
    }

    public boolean connect() {
        System.out.println("🔌 Tentative de connexion au port série : " + portDescriptor);

        // Liste des ports disponibles pour debug
        SerialPort[] ports = SerialPort.getCommPorts();
        System.out.println("Ports disponibles :");
        for (SerialPort p : ports) {
            System.out.println(" - " + p.getSystemPortName() + " (" + p.getDescriptivePortName() + ")");
        }

        try {
            serialPort = SerialPort.getCommPort(portDescriptor);
            serialPort.setBaudRate(115200);
            if (serialPort.openPort()) {
                System.out.println("✅ Port série " + portDescriptor + " ouvert avec succès.");
                serialPort.setComPortTimeouts(SerialPort.TIMEOUT_WRITE_BLOCKING | SerialPort.TIMEOUT_READ_BLOCKING,
                        1000,
                        0);
                outputStream = serialPort.getOutputStream();
                System.out.println("✅ Flux de sortie série initialisé.");
                return true;
            } else {
                System.err
                        .println("❌ Impossible d'ouvrir le port série " + portDescriptor + " (Occupé ou inexistant).");
                return false;
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur critique Port Série (" + portDescriptor + ") : " + e.getMessage());
            return false;
        }
    }

    public void disconnect() {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
            System.out.println("Port série fermé.");
        }
    }

    public void send(String message) {
        if (outputStream == null || !serialPort.isOpen()) {
            System.err.println("⚠️ Port fermé, impossible d'envoyer : " + message);
            return;
        }

        try {
            // Re-implementation requested by user:
            // Attente du signal OK avant d'envoyer
            // On attend jusqu'à 2 secondes le signal "OK"
            if (!waitForAck("OK", 2000)) {
                System.err.println("❌ Timeout: Pas de signal 'OK' reçu. Envoi annulé.");
                return;
            }

            // Envoi
            outputStream.write(message.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            System.out.println("Série envoyé : " + message.trim());

        } catch (Exception e) {
            System.err.println("❌ Erreur d'écriture série : " + e.getMessage());
        }
    }

    private boolean waitForAck(String expectedToken, int timeoutMs) {
        long startTime = System.currentTimeMillis();
        StringBuilder buffer = new StringBuilder();

        try {
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                if (serialPort.bytesAvailable() > 0) {
                    byte[] readBuffer = new byte[serialPort.bytesAvailable()];
                    int numRead = serialPort.readBytes(readBuffer, readBuffer.length);
                    if (numRead > 0) {
                        String received = new String(readBuffer, 0, numRead, StandardCharsets.UTF_8);
                        buffer.append(received);

                        // Vérifier si le token est présent
                        if (buffer.toString().contains(expectedToken)) {
                            // System.out.println("✅ Signal '" + expectedToken + "' reçu.");
                            return true;
                        }
                    }
                }
                Thread.sleep(10); // Petite pause pour éviter de surcharger le CPU
            }
        } catch (Exception e) {
            System.err.println("⚠️ Erreur lors de l'attente du signal : " + e.getMessage());
        }

        return false;
    }
}
