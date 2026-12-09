// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import es.deusto.sd.ecoembes.exception.PlantCommunicationException;

/** Adapta el contrato común a una petición y una respuesta por conexión TCP. */
@Component("CONTSOCKET")
public class ContSocketGateway implements RecyclingPlantGateway {

    private final String host;
    private final int port;
    private final int timeoutMillis;

    public ContSocketGateway(@Value("${ecoembes.plants.contsocket.host}") String host,
            @Value("${ecoembes.plants.contsocket.port}") int port,
            @Value("${ecoembes.plants.timeout-ms}") long timeoutMillis) {
        this.host = host;
        this.port = port;
        this.timeoutMillis = Math.toIntExact(timeoutMillis);
    }

    @Override
    public double getCapacity(LocalDate date) {
        String[] parts = exchange("CAPACITY|" + date).split("\\|", -1);
        if (parts.length != 3 || !parts[0].equals("OK") || !parts[1].equals(date.toString())) {
            throw new PlantCommunicationException("Respuesta de capacidad no válida de ContSocket.");
        }
        try {
            double tons = Double.parseDouble(parts[2]);
            if (!Double.isFinite(tons) || tons < 0) {
                throw new PlantCommunicationException("Capacidad no válida de ContSocket.");
            }
            return tons;
        } catch (NumberFormatException exception) {
            throw new PlantCommunicationException("ContSocket devolvió una capacidad no numérica.", exception);
        }
    }

    @Override
    public void notifyAssignment(PlantAssignmentNotice notice) {
        String request = "ASSIGNMENT|" + notice.assignmentId() + "|" + notice.date() + "|"
                + notice.containerCount() + "|" + notice.packageCount();
        if (!exchange(request).equals("OK|" + notice.assignmentId())) {
            throw new PlantCommunicationException("ContSocket no confirmó la notificación de asignación.");
        }
    }

    private String exchange(String message) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer.write(message);
            writer.write('\n');
            writer.flush();
            return readLine(reader);
        } catch (IOException exception) {
            throw new PlantCommunicationException("No se pudo comunicar con ContSocket.", exception);
        }
    }

    private String readLine(BufferedReader reader) throws IOException {
        var line = new StringBuilder();
        for (int c; (c = reader.read()) != -1;) {
            if (c == '\n') {
                return line.toString();
            }
            if (line.length() == 512) {
                throw new IOException("Respuesta TCP demasiado larga.");
            }
            if (c != '\r') {
                line.append((char) c);
            }
        }
        throw new IOException("Respuesta TCP incompleta.");
    }
}
