// Adaptación del Prototipo 2 preparada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import es.deusto.sd.ecoembes.DataInitializer;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.service.AuthAppService;
import es.deusto.sd.ecoembes.state.ServerState;

/** Dobles para las pruebas de P1 durante la transición a JPA. */
public class PartialPersistenceFixture {

    private final EmployeeDAO employees = mock(EmployeeDAO.class);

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
        new DataInitializer(employees).run(null);
    }

    public AuthAppService auth(ServerState state) {
        return new AuthAppService(state, employees);
    }
}
