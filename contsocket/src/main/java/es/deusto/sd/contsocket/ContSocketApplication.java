// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.contsocket;

import java.io.IOException;
import java.util.Objects;
import java.util.Properties;
import es.deusto.sd.contsocket.service.ContSocketPlantService;
import es.deusto.sd.contsocket.socket.ContSocketServer;
import es.deusto.sd.contsocket.socket.PlantSocketHandler;

public class ContSocketApplication {

    public static void main(String[] args) throws IOException {
        var properties = new Properties();
        try (var input = ContSocketApplication.class.getResourceAsStream("/application.properties")) {
            properties.load(Objects.requireNonNull(input, "Falta application.properties"));
        }
        String host = System.getProperty("contsocket.host", properties.getProperty("contsocket.host"));
        int port = Integer.parseInt(System.getProperty("contsocket.port", properties.getProperty("contsocket.port")));
        int timeout = Integer.parseInt(properties.getProperty("contsocket.timeout-ms"));
        var handler = new PlantSocketHandler(new ContSocketPlantService());
        new ContSocketServer(handler).serve(host, port, timeout);
    }
}
