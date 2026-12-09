// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.util.Map;
import org.springframework.stereotype.Component;
import es.deusto.sd.ecoembes.exception.NotFoundException;

@Component
public class RecyclingPlantGatewayFactory {

    private final Map<String, RecyclingPlantGateway> instances;

    public RecyclingPlantGatewayFactory(Map<String, RecyclingPlantGateway> instances) {
        this.instances = Map.copyOf(instances);
    }

    public RecyclingPlantGateway getGateway(String plantId) {
        RecyclingPlantGateway gateway = instances.get(plantId);
        if (gateway == null) {
            throw new NotFoundException("No existe un gateway para la planta: " + plantId);
        }
        return gateway;
    }
}
