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

        serialPort = SerialPort.getCommPort(portDescriptor);

        // Configuration similaire au server.py (115200, 8, N, 1)
        serialPort.setBaudRate(115200);

        // En Java, openPort() suffit souvent, mais on peut préciser les params
        if (serialPort.openPort()) {
            System.out.println("✅ Port série " + portDescriptor + " ouvert avec succès.");
            serialPort.setComPortTimeouts(SerialPort.TIMEOUT_WRITE_BLOCKING, 0, 0);
            outputStream = serialPort.getOutputStream();
            return true;
        } else {
            System.err.println("❌ Impossible d'ouvrir le port série " + portDescriptor);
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
            // Tentative de reconnexion ?
            System.err.println("⚠️ Port fermé, impossible d'envoyer : " + message);
            return;
        }

        try {
            // On ajoute \n comme attendu par server.py
            String payload = message + "\n";
            outputStream.write(payload.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            System.out.println("📤 Série envoyé : " + message);
        } catch (Exception e) {
            System.err.println("❌ Erreur d'écriture série : " + e.getMessage());
        }
    }
}
