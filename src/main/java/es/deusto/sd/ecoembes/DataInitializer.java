// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes;

import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.dao.RecyclingPlantDAO;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.domain.ContainerReading;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.domain.FillLevel;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;

/** Carga ejemplos de P1 sin sobrescribir los datos de las ejecuciones anteriores. */
@Component
public class DataInitializer implements ApplicationRunner {

    private final EmployeeDAO employees;
    private final ContainerDAO containers;
    private final RecyclingPlantDAO plants;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataInitializer(EmployeeDAO employees, ContainerDAO containers, RecyclingPlantDAO plants) {
        this.employees = employees;
        this.containers = containers;
        this.plants = plants;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        addEmployee(1L, "Ana García", "ana.garcia@ecoembes.es", "ana123");
        addEmployee(2L, "Luis Pérez", "luis.perez@ecoembes.es", "luis123");
        addEmployee(3L, "Marta Ruiz", "marta.ruiz@ecoembes.es", "marta123");
        addPlant("PLASSB", "PlasSB Ltd.");
        addPlant("CONTSOCKET", "ContSocket Ltd.");
        LocalDate today = LocalDate.now();
        addContainer(today, "CONT-001", "Calle Ercilla 10, Bilbao", "48009", 2000, 400);
        addContainer(today, "CONT-002", "Gran Vía 25, Bilbao", "48009", 2000, 1200);
        addContainer(today, "CONT-003", "Calle Licenciado Poza 30, Bilbao", "48011", 1500, 1450);
        addContainer(today, "CONT-004", "Avenida de las Universidades 24, Bilbao", "48007", 2500, 900);
        addContainer(today, "CONT-005", "Calle Rodríguez Arias 8, Bilbao", "48007", 1800, 1500);
        addContainer(today, "CONT-006", "Calle Dato 10, Vitoria-Gasteiz", "01001", 2000, 1900);
        addContainer(today, "CONT-007", "Calle Postas 5, Vitoria-Gasteiz", "01001", 1500, 700);
        addContainer(today, "CONT-008", "Paseo de Salamanca 3, Donostia", "20003", 2200, 1300);
        addContainer(today, "CONT-009", "Calle Loyola 7, Donostia", "20003", 1600, 1600);
        addContainer(today, "CONT-010", "Avenida de Navarra 12, Donostia", "20013", 2000, 1000);
    }

    private void addEmployee(long id, String name, String email, String demoPassword) {
        if (!employees.existsById(id)) {
            employees.save(new Employee(id, name, email, encoder.encode(demoPassword)));
        }
    }

    private void addPlant(String id, String name) {
        if (!plants.existsById(id)) {
            plants.save(new RecyclingPlant(id, name));
        }
    }

    private void addContainer(LocalDate today, String id, String address, String postalCode,
            int capacity, int countToday) {
        if (containers.existsById(id)) {
            return;
        }
        Container container = new Container(id, address, postalCode, capacity);
        for (int day = 4; day >= 0; day--) {
            int count = countToday * (5 - day) / 5;
            container.addReading(new ContainerReading(today.minusDays(day), count,
                    FillLevel.fromRatio(count, capacity)));
        }
        containers.save(container);
    }
}
