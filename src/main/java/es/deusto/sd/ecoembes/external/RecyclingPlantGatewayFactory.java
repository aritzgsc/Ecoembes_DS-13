// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import es.deusto.sd.ecoembes.exception.NotFoundException;

@Component
public class RecyclingPlantGatewayFactory {

    private final String plasSbBaseUrl;
    private final String contSocketHost;
    private final int contSocketPort;
    private final Duration timeout;
    private final ConcurrentMap<String, RecyclingPlantGateway> instances = new ConcurrentHashMap<>();

    public RecyclingPlantGatewayFactory(@Value("${ecoembes.plants.plassb.base-url}") String plasSbBaseUrl,
            @Value("${ecoembes.plants.contsocket.host}") String contSocketHost,
            @Value("${ecoembes.plants.contsocket.port}") int contSocketPort,
            @Value("${ecoembes.plants.timeout-ms}") long timeoutMillis) {
        this.plasSbBaseUrl = plasSbBaseUrl;
        this.contSocketHost = contSocketHost;
        this.contSocketPort = contSocketPort;
        this.timeout = Duration.ofMillis(timeoutMillis);
    }

    public RecyclingPlantGateway getGateway(String plantId) {
        // Una instancia por identificador. Los AppService solo conocen el contrato.
        return instances.computeIfAbsent(plantId, this::createGateway);
    }

    private RecyclingPlantGateway createGateway(String plantId) {
        return switch (plantId) {
            case "PLASSB" -> new PlasSBGateway(plasSbBaseUrl, timeout);
            case "CONTSOCKET" -> new ContSocketGateway(contSocketHost, contSocketPort, timeout);
            default -> throw new NotFoundException("No existe un gateway para la planta: " + plantId);
        };
    }
}
