// Adaptación del Prototipo 2 preparada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.AssignmentDAO;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.domain.ContainerReading;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.domain.FillLevel;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.ConflictException;
import es.deusto.sd.ecoembes.exception.PlantCommunicationException;

class AssignmentValidationOrderTest {

    @Test
    void resuelveErroresLocalesAntesDeConsultarUnaPlantaCaida() {
        LocalDate date = LocalDate.now().plusDays(1);
        var employee = new Employee(1L, "Ana", "ana@example.test", "hash");
        var container = new Container("CONT-001", "Calle 1", "48009", 100);
        container.addReading(new ContainerReading(date.minusDays(1), 80, FillLevel.ORANGE));
        var containers = mock(ContainerAppService.class);
        var plants = mock(PlantAppService.class);
        var assignments = mock(AssignmentDAO.class);
        when(containers.getContainer("CONT-001")).thenReturn(container);
        when(plants.getPlant("PLASSB")).thenReturn(new RecyclingPlant("PLASSB", "PlasSB Ltd."));
        when(plants.getTotalCapacity("PLASSB", date)).thenThrow(new PlantCommunicationException("Planta caída"));
        var service = new AssignmentAppService(containers, plants, assignments);

        assertThrows(BadRequestException.class, () -> service.assignContainers(employee, "PLASSB", date, List.of()));
        when(assignments.findAssignedContainerIds(date, List.of("CONT-001"))).thenReturn(List.of("CONT-001"));
        assertThrows(ConflictException.class, () -> service.assignContainers(employee, "PLASSB", date, List.of("CONT-001")));
        verify(plants, never()).getTotalCapacity("PLASSB", date);

        when(assignments.findAssignedContainerIds(date, List.of("CONT-001"))).thenReturn(List.of());
        assertThrows(PlantCommunicationException.class,
                () -> service.assignContainers(employee, "PLASSB", date, List.of("CONT-001")));
        verify(plants).getTotalCapacity("PLASSB", date);
    }
}
