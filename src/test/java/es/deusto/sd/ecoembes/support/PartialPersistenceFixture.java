// Adaptación del Prototipo 2 preparada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import es.deusto.sd.ecoembes.DataInitializer;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.service.AuthAppService;
import es.deusto.sd.ecoembes.state.ServerState;
import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.service.ContainerAppService;

/** Dobles para las pruebas de P1 durante la transición a JPA. */
public class PartialPersistenceFixture {

    private final EmployeeDAO employees = mock(EmployeeDAO.class);
    private final ContainerDAO containers = mock(ContainerDAO.class);

    public PartialPersistenceFixture() {
        Map<Long, Employee> people = new TreeMap<>();
        when(employees.existsById(anyLong())).thenAnswer(call -> people.containsKey(call.getArgument(0)));
        when(employees.save(any(Employee.class))).thenAnswer(call -> {
            Employee employee = call.getArgument(0);
            people.put(employee.getId(), employee);
            return employee;
        });
        when(employees.findByEmailIgnoreCase(anyString())).thenAnswer(call -> people.values().stream()
                .filter(employee -> employee.getEmail().equalsIgnoreCase(call.getArgument(0))).findFirst());
        Map<String, Container> bins = new TreeMap<>();
        when(containers.existsById(anyString())).thenAnswer(call -> bins.containsKey(call.getArgument(0)));
        when(containers.findById(anyString())).thenAnswer(call -> Optional.ofNullable(bins.get(call.getArgument(0))));
        when(containers.save(any(Container.class))).thenAnswer(call -> {
            Container container = call.getArgument(0);
            bins.put(container.getId(), container);
            return container;
        });
        when(containers.saveAndFlush(any(Container.class))).thenAnswer(call -> containers.save(call.getArgument(0)));
        when(containers.findAllByOrderByIdAsc()).thenAnswer(call -> List.copyOf(bins.values()));
        when(containers.findByPostalCodeOrderByIdAsc(anyString())).thenAnswer(call -> bins.values().stream()
                .filter(container -> container.getPostalCode().equals(call.getArgument(0))).toList());
        new DataInitializer(employees, containers).run(null);
    }

    public AuthAppService auth(ServerState state) {
        return new AuthAppService(state, employees);
    }

    public ContainerAppService containers() {
        return new ContainerAppService(containers);
    }
}
