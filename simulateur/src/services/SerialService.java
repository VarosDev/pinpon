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
                byte[] buffer = new byte[248];
                for (int i = 0; i < 248; i++) {
                    buffer[i] = 'a';
                }
                buffer[245] = '\n';
                System.out.println("size writen:" + serialPort.writeBytes(buffer, 247));
                System.out.println(serialPort.bytesAvailable());
                System.out.println("size: " + serialPort.readBytes(buffer, 246));
                System.out.println(new String(buffer));
                System.out.println(serialPort.bytesAvailable());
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
            // Tentative de reconnexion ?
            System.err.println("⚠️ Port fermé, impossible d'envoyer : " + message);
            return;
        }

        try {
            // On ajoute \n comme attendu par server.py
            String payload = message + "\n";
            outputStream.write(payload.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            System.out.println("dedeSérie envoyé : " + message);
            System.out.println("toto");
            byte[] buffer = new byte[payload.length()];
            serialPort.readBytes(buffer, payload.length() - 1);
            System.out.println("📥 Série reçu : " + new String(buffer));
        } catch (Exception e) {
            System.err.println("❌ Erreur d'écriture série : " + e.getMessage());
        }
    }
}
