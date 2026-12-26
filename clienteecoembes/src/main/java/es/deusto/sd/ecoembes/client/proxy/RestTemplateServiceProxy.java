// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.proxy;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import es.deusto.sd.ecoembes.client.dto.ErrorDTO;
import es.deusto.sd.ecoembes.client.dto.ContainerDTO;
import es.deusto.sd.ecoembes.client.dto.PlantDTO;
import es.deusto.sd.ecoembes.client.dto.AssignmentDTO;
import es.deusto.sd.ecoembes.client.dto.AssignmentRequestDTO;
import es.deusto.sd.ecoembes.client.dto.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.dto.ContainerReadingDTO;
import es.deusto.sd.ecoembes.client.dto.ContainerCreateDTO;
import es.deusto.sd.ecoembes.client.dto.LoginRequestDTO;
import es.deusto.sd.ecoembes.client.dto.LoginResponseDTO;

/** Encapsula las peticiones HTTP, la conversión de DTO y los errores de la API. */
@Service
public class RestTemplateServiceProxy implements IEcoembesServiceProxy {
    private final RestTemplate restTemplate;
    private final String apiBaseUrl;

    public RestTemplateServiceProxy(@Value("${api.base.url}") String apiBaseUrl) {
        this.apiBaseUrl = apiBaseUrl.endsWith("/") ? apiBaseUrl + "api" : apiBaseUrl + "/api";
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public long login(String email, String password) {
        LoginResponseDTO response = request(() -> restTemplate.postForObject(
                apiBaseUrl + "/auth/login", new LoginRequestDTO(email, password), LoginResponseDTO.class));
        if (response == null) {
            throw new ServiceProxyException(502, "El servidor no ha devuelto el token.");
        }
        return response.token();
    }

    @Override
    public void logout(long token) {
        request(() -> restTemplate.postForObject(apiBaseUrl + "/auth/logout?token={token}",
                null, Void.class, token));
    }

    @Override
    public List<ContainerDTO> getContainers(long token) {
        return getList(apiBaseUrl + "/containers?token={token}",
                new ParameterizedTypeReference<List<ContainerDTO>>() {}, token);
    }

    @Override
    public ContainerDTO createContainer(String id, String address, String postalCode, int capacity, long token) {
        ContainerDTO response = request(() -> restTemplate.postForObject(apiBaseUrl + "/containers?token={token}",
                new ContainerCreateDTO(id, address, postalCode, capacity), ContainerDTO.class, token));
        if (response == null) {
            throw new ServiceProxyException(502, "El servidor no ha devuelto el contenedor creado.");
        }
        return response;
    }

    @Override
    public List<ContainerDTO> getContainersByZone(String postalCode, LocalDate date, long token) {
        return getList(apiBaseUrl + "/zones/{postalCode}/containers?date={date}&token={token}",
                new ParameterizedTypeReference<List<ContainerDTO>>() {}, postalCode, date, token);
    }

    @Override
    public List<ContainerReadingDTO> getContainerReadings(String containerId, LocalDate from, LocalDate to, long token) {
        return getList(apiBaseUrl + "/containers/{containerId}/readings?from={from}&to={to}&token={token}",
                new ParameterizedTypeReference<List<ContainerReadingDTO>>() {}, containerId, from, to, token);
    }

    @Override
    public List<PlantDTO> getPlants(long token) {
        return getList(apiBaseUrl + "/plants?token={token}",
                new ParameterizedTypeReference<List<PlantDTO>>() {}, token);
    }

    @Override
    public PlantCapacityDTO getPlantCapacity(String plantId, LocalDate date, long token) {
        PlantCapacityDTO response = request(() -> restTemplate.getForObject(
                apiBaseUrl + "/plants/{plantId}/capacity?date={date}&token={token}",
                PlantCapacityDTO.class, plantId, date, token));
        if (response == null) {
            throw new ServiceProxyException(502, "El servidor no ha devuelto la capacidad.");
        }
        return response;
    }

    @Override
    public List<AssignmentDTO> getAssignments(String plantId, LocalDate date, long token) {
        if (date == null) {
            return getList(apiBaseUrl + "/plants/{plantId}/assignments?token={token}",
                    new ParameterizedTypeReference<List<AssignmentDTO>>() {}, plantId, token);
        }
        return getList(apiBaseUrl + "/plants/{plantId}/assignments?date={date}&token={token}",
                new ParameterizedTypeReference<List<AssignmentDTO>>() {}, plantId, date, token);
    }

    @Override
    public AssignmentDTO assignContainers(String plantId, LocalDate date, List<String> containerIds, long token) {
        AssignmentDTO response = request(() -> restTemplate.postForObject(
                apiBaseUrl + "/plants/{plantId}/assignments?token={token}",
                new AssignmentRequestDTO(date, containerIds), AssignmentDTO.class, plantId, token));
        if (response == null) {
            throw new ServiceProxyException(502, "El servidor no ha devuelto la asignación registrada.");
        }
        return response;
    }

    private <T> List<T> getList(String url, ParameterizedTypeReference<List<T>> type, Object... variables) {
        List<T> result = request(() -> restTemplate.exchange(url, HttpMethod.GET, null, type, variables).getBody());
        return result == null ? List.of() : result;
    }

    private <T> T request(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (RestClientResponseException e) {
            ErrorDTO error;
            try {
                error = e.getResponseBodyAs(ErrorDTO.class);
            } catch (RuntimeException invalidBody) {
                error = null;
            }
            String message = error == null || error.message() == null
                    ? "El servidor ha rechazado la operación." : error.message();
            throw new ServiceProxyException(e.getStatusCode().value(), message);
        } catch (ResourceAccessException e) {
            throw new ServiceProxyException(503, "No se puede contactar con el servidor Ecoembes.");
        } catch (RestClientException e) {
            throw new ServiceProxyException(502, "No se ha podido interpretar la respuesta del servidor.");
        }
    }
}
