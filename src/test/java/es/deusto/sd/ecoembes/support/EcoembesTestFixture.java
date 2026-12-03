// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import es.deusto.sd.ecoembes.DataInitializer;
import es.deusto.sd.ecoembes.dao.AssignmentDAO;
import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.dao.PlantCapacityDAO;
import es.deusto.sd.ecoembes.dao.RecyclingPlantDAO;
import es.deusto.sd.ecoembes.domain.Assignment;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.domain.PlantCapacityRecord;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;
import es.deusto.sd.ecoembes.external.RecyclingPlantGateway;
import es.deusto.sd.ecoembes.external.RecyclingPlantGatewayFactory;
import es.deusto.sd.ecoembes.service.AssignmentAppService;
import es.deusto.sd.ecoembes.service.AuthAppService;
import es.deusto.sd.ecoembes.service.ContainerAppService;
import es.deusto.sd.ecoembes.service.PlantAppService;
import es.deusto.sd.ecoembes.state.ServerState;

/** Dobles de los DAO para conservar las pruebas unitarias y de fachada de P1. */
public class EcoembesTestFixture {

    public final EmployeeDAO employees = mock(EmployeeDAO.class);
    public final ContainerDAO containers = mock(ContainerDAO.class);
    public final RecyclingPlantDAO plants = mock(RecyclingPlantDAO.class);
    public final PlantCapacityDAO capacities = mock(PlantCapacityDAO.class);
    public final AssignmentDAO assignments = mock(AssignmentDAO.class);

    private final Map<Long, Employee> people = new TreeMap<>();
    private final Map<String, Container> bins = new TreeMap<>();
    private final TreeMap<String, RecyclingPlant> facilities = new TreeMap<>();
    private final Map<String, TreeMap<LocalDate, PlantCapacityRecord>> history = new TreeMap<>();
    private final List<Assignment> storedAssignments = new ArrayList<>();
    private final Set<Long> deliveredAssignments = new HashSet<>();

    public EcoembesTestFixture() {
        when(employees.existsById(anyLong())).thenAnswer(call -> people.containsKey(call.getArgument(0)));
        when(employees.save(any(Employee.class))).thenAnswer(call -> {
            Employee employee = call.getArgument(0);
            people.put(employee.getId(), employee);
            return employee;
        });
        when(employees.findByEmailIgnoreCase(anyString())).thenAnswer(call -> people.values().stream()
                .filter(employee -> employee.getEmail().equalsIgnoreCase(call.getArgument(0))).findFirst());
        when(containers.existsById(anyString())).thenAnswer(call -> bins.containsKey(call.getArgument(0)));
        when(containers.findById(anyString())).thenAnswer(call -> Optional.ofNullable(bins.get(call.getArgument(0))));
        when(containers.save(any(Container.class))).thenAnswer(call -> saveContainer(call.getArgument(0)));
        when(containers.saveAndFlush(any(Container.class))).thenAnswer(call -> saveContainer(call.getArgument(0)));
        when(containers.findAllByOrderByIdAsc()).thenAnswer(call -> List.copyOf(bins.values()));
        when(containers.findByPostalCodeOrderByIdAsc(anyString())).thenAnswer(call -> bins.values().stream()
                .filter(container -> container.getPostalCode().equals(call.getArgument(0))).toList());
        when(plants.existsById(anyString())).thenAnswer(call -> facilities.containsKey(call.getArgument(0)));
        when(plants.findById(anyString())).thenAnswer(call -> Optional.ofNullable(facilities.get(call.getArgument(0))));
        when(plants.findAllByOrderByIdDesc()).thenAnswer(call -> List.copyOf(facilities.descendingMap().values()));
        when(plants.save(any(RecyclingPlant.class))).thenAnswer(call -> {
            RecyclingPlant plant = call.getArgument(0);
            facilities.put(plant.getId(), plant);
            return plant;
        });
        when(capacities.findByPlant_IdAndDate(anyString(), any(LocalDate.class))).thenAnswer(call ->
                Optional.ofNullable(capacityHistory(call.getArgument(0)).get(call.getArgument(1))));
        when(capacities.findByPlant_IdOrderByDateAsc(anyString())).thenAnswer(call ->
                List.copyOf(capacityHistory(call.getArgument(0)).values()));
        when(capacities.saveAndFlush(any(PlantCapacityRecord.class))).thenAnswer(call -> {
            PlantCapacityRecord row = call.getArgument(0);
            capacityHistory(row.getPlantId()).put(row.getDate(), row);
            return row;
        });
        when(assignments.findAssignedContainerIds(any(LocalDate.class), anyList())).thenAnswer(call -> {
            LocalDate date = call.getArgument(0);
            List<String> ids = call.getArgument(1);
            return storedAssignments.stream().filter(a -> a.getDate().equals(date))
                    .flatMap(a -> a.getContainers().stream()).map(Container::getId).filter(ids::contains).toList();
        });
        when(assignments.findByPlant_IdAndDateOrderByIdAsc(anyString(), any(LocalDate.class))).thenAnswer(call ->
                findAssignments(call.getArgument(0), call.getArgument(1)));
        when(assignments.findByPlant_IdOrderByIdAsc(anyString())).thenAnswer(call ->
                findAssignments(call.getArgument(0), null));
        when(assignments.sumAssignedTons(anyString(), any(LocalDate.class))).thenAnswer(call ->
                findAssignments(call.getArgument(0), call.getArgument(1)).stream()
                        .mapToDouble(Assignment::getTotalTons).sum());
        when(assignments.findByNotifiedFalseOrderByIdAsc()).thenAnswer(call -> storedAssignments.stream()
                .filter(assignment -> !deliveredAssignments.contains(assignment.getId())).toList());
        doAnswer(call -> {
            deliveredAssignments.add(call.getArgument(0));
            return null;
        }).when(assignments).markNotified(anyLong());
        when(assignments.saveAndFlush(any(Assignment.class))).thenAnswer(call -> {
            Assignment draft = call.getArgument(0);
            Assignment assignment = new Assignment(storedAssignments.size() + 1L, draft.getPlant(), draft.getDate(),
                    draft.getContainers(), draft.getTotalPackages(), draft.getTotalTons(), draft.getAssignedBy());
            storedAssignments.add(assignment);
            return assignment;
        });
        new DataInitializer(employees, containers, plants).run(null);
    }

    private Container saveContainer(Container container) {
        bins.put(container.getId(), container);
        return container;
    }

    private TreeMap<LocalDate, PlantCapacityRecord> capacityHistory(String plantId) {
        return history.computeIfAbsent(plantId, ignored -> new TreeMap<>());
    }

    private List<Assignment> findAssignments(String plantId, LocalDate date) {
        return storedAssignments.stream()
                .filter(a -> a.getPlant().getId().equals(plantId))
                .filter(a -> date == null || a.getDate().equals(date)).toList();
    }

    public ContainerAppService containers() {
        return new ContainerAppService(containers);
    }

    public AuthAppService auth(ServerState state) {
        return new AuthAppService(state, employees);
    }

    public PlantAppService plants() {
        return plants(Map.of("PLASSB", new TestPlasSBGateway(), "CONTSOCKET", new TestContSocketGateway()));
    }

    public PlantAppService plants(Map<String, RecyclingPlantGateway> gateways) {
        RecyclingPlantGatewayFactory factory = mock(RecyclingPlantGatewayFactory.class);
        gateways.forEach((id, gateway) -> when(factory.getGateway(id)).thenReturn(gateway));
        when(factory.getGateway("NO-EXISTE")).thenThrow(
                new es.deusto.sd.ecoembes.exception.NotFoundException("Planta de prueba inexistente."));
        return new PlantAppService(plants, capacities, factory);
    }

    public AssignmentAppService assignments(ContainerAppService containerService, PlantAppService plantService) {
        return new AssignmentAppService(containerService, plantService, assignments);
    }
}
