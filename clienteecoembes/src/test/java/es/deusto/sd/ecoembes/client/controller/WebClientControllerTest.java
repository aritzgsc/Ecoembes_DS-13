// Pruebas P3 elaboradas con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.controller;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import es.deusto.sd.ecoembes.client.dto.*;
import es.deusto.sd.ecoembes.client.proxy.IEcoembesServiceProxy;
import es.deusto.sd.ecoembes.client.proxy.ServiceProxyException;

/** Verifica coordinación y contexto de la sesión, sin servidor ni base de datos. */
class WebClientControllerTest {
    private TestProxy proxy;
    private WebClientController controller;
    private MockHttpSession session;

    @BeforeEach
    void prepare() {
        proxy = new TestProxy();
        controller = new WebClientController(proxy);
        session = new MockHttpSession();
    }

    @Test
    void loginStoresTokenInSession() {
        assertEquals("redirect:/", controller.login("personal@example.test", "demo",
                session, new RedirectAttributesModelMap()));
        assertEquals(123L, session.getAttribute("token"));
        assertNull(session.getAttribute("password"));
        assertEquals("home", controller.home(session));
    }

    @Test
    void protectedPageNeedsSession() {
        assertEquals("redirect:/login", controller.containers(session, new ExtendedModelMap()));
        assertEquals(0, proxy.calls);
    }

    @Test
    void logoutInvalidatesOnlyOwnSession() {
        session.setAttribute("token", 123L);
        MockHttpSession otherSession = new MockHttpSession();
        otherSession.setAttribute("token", 789L);
        assertEquals("redirect:/login", controller.logout(session, new RedirectAttributesModelMap()));
        assertEquals(123L, proxy.lastToken);
        assertTrue(session.isInvalid());
        assertEquals(789L, otherSession.getAttribute("token"));
    }

    @Test
    void assignmentPassesSelectionAndTokenAndRedirects() {
        LocalDate date = LocalDate.now();
        List<String> containers = List.of("CONT-001", "CONT-002");
        session.setAttribute("token", 123L);
        RedirectAttributesModelMap result = new RedirectAttributesModelMap();
        assertEquals("redirect:/assignments", controller.assignContainers("PLASSB", date, containers, session, result));
        assertEquals(123L, proxy.lastToken);
        assertEquals("PLASSB", proxy.lastPlant);
        assertEquals(date, proxy.lastDate);
        assertEquals(containers, proxy.lastContainers);
        assertEquals("PLASSB", result.get("plantId"));
        assertEquals(date.toString(), result.get("date"));
        assertTrue(result.getFlashAttributes().get("success").toString().contains("100 envases"));
    }

    @Test
    void conflictIsShownWithoutInvalidatingSession() {
        LocalDate date = LocalDate.now();
        List<String> containers = List.of("CONT-001");
        session.setAttribute("token", 123L);
        proxy.failure = new ServiceProxyException(409, "Capacidad insuficiente.");
        RedirectAttributesModelMap result = new RedirectAttributesModelMap();
        assertEquals("redirect:/assignments", controller.assignContainers("PLASSB", date, containers, session, result));
        assertEquals("Capacidad insuficiente.", result.getFlashAttributes().get("error"));
        assertNull(result.getFlashAttributes().get("success"));
        assertFalse(session.isInvalid());
    }

    @Test
    void invalidTokenReturnsToLogin() {
        session.setAttribute("token", 123L);
        proxy.failure = new ServiceProxyException(401, "Token no activo.");
        assertEquals("redirect:/login", controller.containers(session, new ExtendedModelMap()));
        assertTrue(session.isInvalid());
    }

    /** Sustituto de la interfaz para probar coordinación sin herramientas de instrumentación. */
    private static class TestProxy implements IEcoembesServiceProxy {
        int calls;
        long lastToken;
        String lastPlant;
        LocalDate lastDate;
        List<String> lastContainers;
        ServiceProxyException failure;

        private void record(long token) {
            calls++;
            lastToken = token;
            if (failure != null) {
                throw failure;
            }
        }

        public long login(String email, String password) { record(123L); return 123L; }
        public void logout(long token) { record(token); }
        public List<ContainerDTO> getContainers(long token) { record(token); return List.of(); }
        public ContainerDTO createContainer(String id, String address, String postalCode, int capacity, long token) {
            throw new UnsupportedOperationException();
        }
        public List<ContainerDTO> getContainersByZone(String postalCode, LocalDate date, long token) {
            throw new UnsupportedOperationException();
        }
        public List<ContainerReadingDTO> getContainerReadings(String id, LocalDate from, LocalDate to, long token) {
            throw new UnsupportedOperationException();
        }
        public List<PlantDTO> getPlants(long token) { throw new UnsupportedOperationException(); }
        public PlantCapacityDTO getPlantCapacity(String plantId, LocalDate date, long token) {
            throw new UnsupportedOperationException();
        }
        public List<AssignmentDTO> getAssignments(String plantId, LocalDate date, long token) {
            throw new UnsupportedOperationException();
        }
        public AssignmentDTO assignContainers(String plantId, LocalDate date, List<String> containerIds, long token) {
            record(token);
            lastPlant = plantId;
            lastDate = date;
            lastContainers = containerIds;
            return new AssignmentDTO(1L, plantId, "PlasSB", date, containerIds,
                    containerIds.size(), 100, 0.003, "personal@example.test", LocalDateTime.now());
        }
    }
}
