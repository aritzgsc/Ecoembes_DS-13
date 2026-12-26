// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.proxy;

import java.util.List;
import java.time.LocalDate;
import es.deusto.sd.ecoembes.client.dto.ContainerDTO;
import es.deusto.sd.ecoembes.client.dto.PlantDTO;
import es.deusto.sd.ecoembes.client.dto.AssignmentDTO;
import es.deusto.sd.ecoembes.client.dto.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.dto.ContainerReadingDTO;

/** Contrato de operaciones remotas visible para el Client Controller. */
public interface IEcoembesServiceProxy {
    long login(String email, String password);
    void logout(long token);
    List<PlantDTO> getPlants(long token);
    List<AssignmentDTO> getAssignments(String plantId, LocalDate date, long token);
    AssignmentDTO assignContainers(String plantId, LocalDate date, List<String> containerIds, long token);
    PlantCapacityDTO getPlantCapacity(String plantId, LocalDate date, long token);
    List<ContainerDTO> getContainers(long token);
    List<ContainerReadingDTO> getContainerReadings(String containerId, LocalDate from, LocalDate to, long token);
    List<ContainerDTO> getContainersByZone(String postalCode, LocalDate date, long token);
    ContainerDTO createContainer(String id, String address, String postalCode, int capacity, long token);
}
