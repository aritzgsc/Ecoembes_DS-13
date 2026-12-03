// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.dao;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.ecoembes.domain.Employee;

public interface EmployeeDAO extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);
}
