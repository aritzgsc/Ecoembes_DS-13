// Pruebas P3 elaboradas con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.proxy;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

/** Comprueba las peticiones del proxy, la conversión JSON y los errores HTTP. */
class RestTemplateServiceProxyTest {
    private RestTemplateServiceProxy proxy;
    private MockRestServiceServer server;
    private static final String BASE = "http://localhost:8080/api";

    @BeforeEach
    void prepare() {
        proxy = new RestTemplateServiceProxy("http://localhost:8080");
        RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(proxy, "restTemplate");
        server = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @Test
    void loginConvertsJsonToken() {
        server.expect(requestTo(BASE + "/auth/login")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"email\":\"personal@example.test\",\"password\":\"demo\"}"))
                .andRespond(withSuccess("{\"token\":123}", MediaType.APPLICATION_JSON));
        assertEquals(123L, proxy.login("personal@example.test", "demo"));
        server.verify();
    }

    @Test
    void logoutUsesNumericToken() {
        server.expect(requestTo(BASE + "/auth/logout?token=123")).andExpect(method(HttpMethod.POST))
                .andRespond(withNoContent());
        proxy.logout(123L);
        server.verify();
    }

    @Test
    void listPreservesNullReading() {
        server.expect(requestTo(BASE + "/containers?token=123")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":"CONT-011","address":"Bilbao","postalCode":"48009","capacity":1000,
                        "packageCount":null,"fillLevel":null,"estimatedTons":null,"readingDate":null}]
                        """, MediaType.APPLICATION_JSON));
        var result = proxy.getContainers(123L);
        assertEquals("48009", result.getFirst().postalCode());
        assertNull(result.getFirst().packageCount());
        assertNull(result.getFirst().readingDate());
        server.verify();
    }

    @Test
    void assignmentUsesRealContractAndDates() {
        LocalDate date = LocalDate.of(2027, 1, 9);
        server.expect(requestTo(BASE + "/plants/PLASSB/assignments?token=123")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"date":"2027-01-09","containerIds":["CONT-001","CONT-002"]}
                        """))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"id":1,"plantId":"PLASSB","plantName":"PlasSB","date":"2027-01-09",
                        "containerIds":["CONT-001","CONT-002"],"containerCount":2,"totalPackages":100,
                        "totalTons":0.003,"assignedBy":"personal@example.test","createdAt":"2027-01-09T12:00:00"}
                        """));
        var result = proxy.assignContainers("PLASSB", date, List.of("CONT-001", "CONT-002"), 123L);
        assertEquals(date, result.date());
        assertEquals(2, result.containerCount());
        assertEquals(100, result.totalPackages());
        server.verify();
    }

    @Test
    void interpretsServerConflict() {
        LocalDate date = LocalDate.of(2027, 1, 9);
        server.expect(requestTo(BASE + "/plants/CONTSOCKET/assignments?token=123"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"Capacidad insuficiente.\"}"));
        ServiceProxyException error = assertThrows(ServiceProxyException.class,
                () -> proxy.assignContainers("CONTSOCKET", date, List.of("CONT-001"), 123L));
        assertEquals(409, error.getStatus());
        assertEquals("Capacidad insuficiente.", error.getMessage());
        server.verify();
    }

    @Test
    void unauthorizedFromServerRemains401() {
        server.expect(requestTo(BASE + "/containers?token=123"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"Token no activo.\"}"));
        ServiceProxyException error = assertThrows(ServiceProxyException.class, () -> proxy.getContainers(123L));
        assertEquals(401, error.getStatus());
        server.verify();
    }
}
