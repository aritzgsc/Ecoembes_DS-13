// Adaptación del Prototipo 2 preparada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.domain.Employee;

/** Inicializa los datos de demostración del hito de persistencia. */
@Component
public class DataInitializer implements ApplicationRunner {

    private final EmployeeDAO employees;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataInitializer(EmployeeDAO employees) {
        this.employees = employees;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        addEmployee(1L, "Ana García", "ana.garcia@ecoembes.es", "ana123");
        addEmployee(2L, "Luis Pérez", "luis.perez@ecoembes.es", "luis123");
        addEmployee(3L, "Marta Ruiz", "marta.ruiz@ecoembes.es", "marta123");
    }

    private void addEmployee(long id, String name, String email, String demoPassword) {
        if (!employees.existsById(id)) {
            employees.save(new Employee(id, name, email, encoder.encode(demoPassword)));
        }
    }
}
