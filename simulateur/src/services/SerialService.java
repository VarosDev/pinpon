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
            // Envoi
            outputStream.write(message.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            System.out.println("Série envoyé : " + message.trim());

            // Lecture de l'écho (optionnel, pour debug)
            // On attend un peu pour laisser le temps au uBit de répondre
            // Thread.sleep(50);
            // if (serialPort.bytesAvailable() > 0) {
            // byte[] buffer = new byte[serialPort.bytesAvailable()];
            // serialPort.readBytes(buffer, buffer.length);
            // System.out.println("📥 Série reçu (Echo/Data) : " + new
            // String(buffer).trim());
            // }
        } catch (Exception e) {
            System.err.println("❌ Erreur d'écriture série : " + e.getMessage());
        }
    }
}
