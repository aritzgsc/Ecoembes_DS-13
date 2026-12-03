// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.springframework.stereotype.Service;

import es.deusto.sd.ecoembes.dao.AssignmentDAO;
import es.deusto.sd.ecoembes.domain.Assignment;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.domain.ContainerReading;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.ConflictException;

/** Registra asignaciones de contenedores a plantas, con auditoría persistente. */
@Service
public class AssignmentAppService {

    private final ContainerAppService containerAppService;
    private final PlantAppService plantAppService;
    private final AssignmentDAO assignmentDao;

    public AssignmentAppService(ContainerAppService containerAppService, PlantAppService plantAppService,
            AssignmentDAO assignmentDao) {
        this.containerAppService = containerAppService;
        this.plantAppService = plantAppService;
        this.assignmentDao = assignmentDao;
    }

    /** Valida capacidad, lecturas y duplicados antes de guardar. */
    public synchronized Assignment assignContainers(Employee by, String plantId, LocalDate date,
            List<String> containerIds) {
        if (date == null) {
            throw new BadRequestException("La fecha de asignación es obligatoria.");
        }
        // 1. Para una fecha presente, se valida la planta antes de comprobar la ventana.
        RecyclingPlant plant = plantAppService.getPlant(plantId);
        PlantAppService.validateCapacityDate(date);

        // 2. La petición debe contener una lista de ids no vacía y sin repetidos.
        if (containerIds == null || containerIds.isEmpty()
                || containerIds.stream().anyMatch(id -> id == null || id.isBlank())
                || new HashSet<>(containerIds).size() != containerIds.size()) {
            throw new BadRequestException("Indica contenedores sin repetir identificadores.");
        }

        // 3. Todos los contenedores solicitados deben existir.
        List<Container> containers = new ArrayList<>();
        for (String id : containerIds) {
            containers.add(containerAppService.getContainer(id));
        }

        // 4. Un contenedor no puede asignarse dos veces en la misma fecha,
        // incluso si la segunda asignación es para una planta diferente.
        List<String> alreadyAssigned = assignmentDao.findAssignedContainerIds(date, containerIds);
        if (!alreadyAssigned.isEmpty()) {
            throw new ConflictException("El contenedor " + alreadyAssigned.getFirst()
                    + " ya está asignado para la fecha " + date + ".");
        }

        // 5. La cantidad se obtiene de la última lectura real; nunca se inventa una.
        long totalPackages = 0;
        double totalTons = 0.0;
        for (Container container : containers) {
            ContainerReading reading = container.getLatestReading()
                    .orElseThrow(() -> new ConflictException("El contenedor " + container.getId()
                            + " no tiene lecturas registradas."));
            totalPackages += reading.getPackageCount();
            totalTons += reading.getTons();
        }

        if (totalPackages > Integer.MAX_VALUE) {
            throw new BadRequestException("La selección supera el máximo de envases permitido.");
        }

        // 6. La capacidad disponible descuenta asignaciones previas a esa planta y fecha.
        double totalCapacity = plantAppService.getTotalCapacity(plantId, date);
        double available = totalCapacity - getAssignedTons(plantId, date);
        if (totalTons > available + 1e-9) {
            throw new ConflictException("La planta no tiene capacidad suficiente para la asignación.");
        }

        // La confirmación de H2 precede a la entrega de la notificación externa.
        Assignment assignment = new Assignment(plant, date, containers, (int) totalPackages, totalTons, by);
        return assignmentDao.saveAndFlush(assignment);
    }

    public List<Assignment> getAssignments(String plantId, LocalDate dateOrNull) {
        plantAppService.getPlant(plantId);
        return dateOrNull == null ? assignmentDao.findByPlant_IdOrderByIdAsc(plantId)
                : assignmentDao.findByPlant_IdAndDateOrderByIdAsc(plantId, dateOrNull);
    }

    public double getAssignedTons(String plantId, LocalDate date) {
        return assignmentDao.sumAssignedTons(plantId, date);
    }
}
