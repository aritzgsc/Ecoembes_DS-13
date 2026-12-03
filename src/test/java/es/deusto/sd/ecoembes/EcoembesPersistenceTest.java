// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.ecoembes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.domain.FillLevel;
import es.deusto.sd.ecoembes.exception.ConflictException;
import es.deusto.sd.ecoembes.exception.UnauthorizedException;
import es.deusto.sd.ecoembes.service.AuthAppService;
import es.deusto.sd.ecoembes.service.ContainerAppService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ecoembes_p2_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "ecoembes.notifications.enabled=false"
})
class EcoembesPersistenceTest {

    @Autowired private AuthAppService auth;
    @Autowired private EmployeeDAO employees;
    @Autowired private ContainerAppService containers;
    @Autowired private ContainerDAO containerDao;

    @Test
    void employeeIsInH2ButSessionEndsOnLogout() {
        long token = auth.login("ANA.GARCIA@ECOEMBES.ES", "ana123");
        assertEquals(1L, auth.validateToken(token).getId());
        assertTrue(employees.findById(1L).isPresent());
        auth.logout(token);
        assertThrows(UnauthorizedException.class, () -> auth.validateToken(token));
    }

    @Test
    void onlyFirstDailyReadingIsStoredInH2() {
        String id = "CONT-TEST-P2";
        containers.createContainer(id, "Calle de prueba", "48001", 100);
        assertTrue(containerDao.findById(id).orElseThrow().getReadings().isEmpty());

        containers.registerReading(id, 85);
        assertThrows(ConflictException.class, () -> containers.registerReading(id, 99));

        var reading = containerDao.findById(id).orElseThrow().getLatestReading().orElseThrow();
        assertEquals(LocalDate.now(), reading.getDate());
        assertEquals(85, reading.getPackageCount());
        assertEquals(FillLevel.RED, reading.getFillLevel());
    }
}
