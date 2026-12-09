// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.ecoembes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import es.deusto.sd.ecoembes.dao.AssignmentDAO;
import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.dao.RecyclingPlantDAO;
import es.deusto.sd.ecoembes.domain.Assignment;
import es.deusto.sd.ecoembes.domain.FillLevel;
import es.deusto.sd.ecoembes.exception.ConflictException;
import es.deusto.sd.ecoembes.exception.PlantCommunicationException;
import es.deusto.sd.ecoembes.exception.UnauthorizedException;
import es.deusto.sd.ecoembes.external.PlantAssignmentNotice;
import es.deusto.sd.ecoembes.service.AssignmentNotificationService;
import es.deusto.sd.ecoembes.service.AuthAppService;
import es.deusto.sd.ecoembes.service.ContainerAppService;
import es.deusto.sd.ecoembes.service.PlantAppService;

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
    @Autowired private AssignmentDAO assignments;
    @Autowired private RecyclingPlantDAO plants;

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

    @Test
    void retriesPendingAssignmentAndMarksItOnlyAfterAcknowledgement() {
        var employee = employees.findById(1L).orElseThrow();
        var plant = plants.findById("PLASSB").orElseThrow();
        var container = containers.createContainer("CONT-AVISO-P2", "Calle de prueba", "48001", 100);
        var date = LocalDate.now();
        var assignment = assignments.saveAndFlush(new Assignment(plant, date, List.of(container),
                85, 0.00255, employee));
        var notice = new PlantAssignmentNotice(assignment.getId(), date, 1, 85);
        var plantService = mock(PlantAppService.class);
        doThrow(new PlantCommunicationException("Planta temporalmente indisponible"))
                .doNothing().when(plantService).notifyAssignment("PLASSB", notice);

        var notifier = new AssignmentNotificationService(assignments, plantService);
        notifier.deliverPending();
        assertTrue(isPending(assignment.getId()));

        notifier.deliverPending();
        assertFalse(isPending(assignment.getId()));
        notifier.deliverPending();
        verify(plantService, times(2)).notifyAssignment("PLASSB", notice);
    }

    private boolean isPending(long id) {
        return assignments.findByNotifiedFalseOrderByIdAsc().stream()
                .anyMatch(assignment -> assignment.getId() == id);
    }
}
