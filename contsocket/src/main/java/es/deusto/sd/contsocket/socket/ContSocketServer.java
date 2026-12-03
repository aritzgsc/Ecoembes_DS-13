// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.contsocket.socket;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class ContSocketServer {

    private static final System.Logger LOG = System.getLogger(ContSocketServer.class.getName());
    private final PlantSocketHandler handler;

    public ContSocketServer(PlantSocketHandler handler) {
        this.handler = handler;
    }

    public void serve(String host, int port, int timeoutMillis) throws IOException {
        try (var server = new ServerSocket(); var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            server.bind(new InetSocketAddress(host, port));
            LOG.log(System.Logger.Level.INFO, "ContSocket escuchando en {0}:{1}", host, Integer.toString(port));
            while (!Thread.currentThread().isInterrupted()) {
                Socket socket = server.accept();
                workers.execute(() -> respond(socket, timeoutMillis));
            }
        }
    }

    private void respond(Socket socket, int timeoutMillis) {
        try (socket;
                var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
            socket.setSoTimeout(timeoutMillis);
            String request = readLine(reader);
            writer.write(request == null ? "ERROR|BAD_REQUEST" : handler.handle(request));
            writer.write('\n');
            writer.flush();
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Conexión TCP cerrada sin respuesta: " + exception.getMessage());
        }
    }

    private String readLine(BufferedReader reader) throws IOException {
        var line = new StringBuilder();
        for (int c; (c = reader.read()) != -1;) {
            if (c == '\n') {
                return line.toString();
            }
            if (line.length() == 512) {
                return null;
            }
            if (c != '\r') {
                line.append((char) c);
            }
        }
        return null;
    }
}
