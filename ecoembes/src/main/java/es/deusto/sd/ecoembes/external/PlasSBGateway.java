// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import es.deusto.sd.ecoembes.exception.PlantCommunicationException;

/** Adapta el contrato común a la API HTTP/JSON de PlasSB. */
@Component("PLASSB")
public class PlasSBGateway implements RecyclingPlantGateway {

    private final RestClient client;

    public PlasSBGateway(@Value("${ecoembes.plants.plassb.base-url}") String baseUrl,
            @Value("${ecoembes.plants.timeout-ms}") long timeoutMillis) {
        Duration timeout = Duration.ofMillis(timeoutMillis);
        HttpClient http = HttpClient.newBuilder().connectTimeout(timeout).build();
        var requestFactory = new JdkClientHttpRequestFactory(http);
        requestFactory.setReadTimeout(timeout);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    @Override
    public double getCapacity(LocalDate date) {
        try {
            CapacityResponse response = client.get()
                    .uri("/api/capacity/{date}", date)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(CapacityResponse.class);
            if (response == null || !date.equals(response.date()) || response.totalTons() == null
                    || !Double.isFinite(response.totalTons()) || response.totalTons() < 0) {
                throw new PlantCommunicationException("Respuesta de capacidad no válida de PlasSB.");
            }
            return response.totalTons();
        } catch (RestClientException exception) {
            throw new PlantCommunicationException("No se pudo consultar la capacidad de PlasSB.", exception);
        }
    }

    @Override
    public void notifyAssignment(PlantAssignmentNotice notice) {
        try {
            var response = client.post().uri("/api/assignments")
                    .contentType(MediaType.APPLICATION_JSON).body(notice)
                    .retrieve().toBodilessEntity();
            if (response.getStatusCode().value() != 204) {
                throw new PlantCommunicationException("Confirmación no válida de PlasSB.");
            }
        } catch (RestClientException exception) {
            throw new PlantCommunicationException("PlasSB no confirmó la notificación de asignación.", exception);
        }
    }

    public record CapacityResponse(LocalDate date, Double totalTons) {
    }
}
