// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import es.deusto.sd.ecoembes.support.EcoembesTestFixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.domain.PlantCapacityRecord;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.NotFoundException;
import es.deusto.sd.ecoembes.support.TestContSocketGateway;
import es.deusto.sd.ecoembes.support.TestPlasSBGateway;
import es.deusto.sd.ecoembes.external.PlantAssignmentNotice;
import es.deusto.sd.ecoembes.external.RecyclingPlantGateway;

/** Pruebas unitarias del servicio de plantas, sin contexto Spring. */
class PlantAppServiceTest {

    private final EcoembesTestFixture fixture = new EcoembesTestFixture();

    private PlantAppService newService() {
        return fixture.plants();
    }

    private PlantAppService withAdditionalGateway(FakeGateway gateway) {
        fixture.plants.save(new RecyclingPlant("FAKE", "Planta de prueba"));
        return fixture.plants(Map.of("PLASSB", new TestPlasSBGateway(),
                "CONTSOCKET", new TestContSocketGateway(), "FAKE", gateway));
    }

    @Test
    void cargaLasDosPlantasConSusIdentificadores() {
        PlantAppService service = newService();

        assertEquals(2, service.getPlants().size());
        Set<String> ids = service.getPlants().stream()
                .map(plant -> plant.getId())
                .collect(Collectors.toSet());
        assertEquals(Set.of("PLASSB", "CONTSOCKET"), ids);
        assertEquals("PlasSB Ltd.", service.getPlant("PLASSB").getName());
        assertEquals("ContSocket Ltd.", service.getPlant("CONTSOCKET").getName());
    }

    @Test
    void consultaCapacidadesSemillaYUltimoDiaPermitido() {
        PlantAppService service = newService();
        LocalDate today = LocalDate.now();

        assertEquals(0.40, service.getTotalCapacity("PLASSB", today), 1e-9);
        assertEquals(0.35, service.getTotalCapacity("PLASSB", today.plusDays(1)), 1e-9);
        assertEquals(0.30, service.getTotalCapacity("CONTSOCKET", today.plusDays(1)), 1e-9);
        assertEquals(0.50, service.getTotalCapacity("PLASSB", today.plusDays(9)), 1e-9);
        assertEquals(0.30, service.getTotalCapacity("CONTSOCKET", today.plusDays(9)), 1e-9);
    }

    @Test
    void historicoGuardaPorFechaYPorPlantaSinBorrarFechasAnteriores() {
        PlantAppService service = newService();
        LocalDate today = LocalDate.now();
        assertTrue(fixture.capacities.findByPlant_IdOrderByDateAsc("PLASSB").isEmpty());

        service.getTotalCapacity("PLASSB", today.plusDays(1));
        service.getTotalCapacity("PLASSB", today);
        service.getTotalCapacity("PLASSB", today); // Repetir fecha no añade otro registro.
        service.getTotalCapacity("CONTSOCKET", today);

        assertEquals(2, fixture.capacities.findByPlant_IdOrderByDateAsc("PLASSB").size());
        assertEquals(today, fixture.capacities.findByPlant_IdOrderByDateAsc("PLASSB").get(0).getDate());
        assertEquals(today.plusDays(1), fixture.capacities.findByPlant_IdOrderByDateAsc("PLASSB").get(1).getDate());
        assertEquals(0.40, fixture.capacities.findByPlant_IdAndDate("PLASSB", today).orElseThrow().getTotalTons(), 1e-9);
        assertEquals(0.35, fixture.capacities.findByPlant_IdAndDate("PLASSB", today.plusDays(1)).orElseThrow().getTotalTons(), 1e-9);
        assertTrue(fixture.capacities.findByPlant_IdAndDate("PLASSB", today.plusDays(2)).isEmpty());
        assertEquals(1, fixture.capacities.findByPlant_IdOrderByDateAsc("CONTSOCKET").size());
        assertEquals(0.30, fixture.capacities.findByPlant_IdAndDate("CONTSOCKET", today).orElseThrow().getTotalTons(), 1e-9);

    }

    @Test
    void registroDeCapacidadValidaYActualizaSinDuplicarFecha() {
        RecyclingPlant plant = new RecyclingPlant("TEST", "Planta test");
        LocalDate date = LocalDate.now();
        PlantCapacityRecord record = new PlantCapacityRecord(plant, date, 0.45);
        assertEquals(date, record.getDate());
        assertEquals(0.45, record.getTotalTons(), 1e-9);
        record.updateTotal(0.50);
        assertEquals(0.50, record.getTotalTons(), 1e-9);

        assertThrows(IllegalArgumentException.class, () -> new PlantCapacityRecord(plant, null, 0.40));
        assertThrows(IllegalArgumentException.class, () -> record.updateTotal(-1));
        assertThrows(IllegalArgumentException.class, () -> record.updateTotal(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> record.updateTotal(Double.POSITIVE_INFINITY));
    }

    @Test
    void rechazaFechasInvalidasAntesDeConsultarElGateway() {
        FakeGateway fake = new FakeGateway();
        PlantAppService service = withAdditionalGateway(fake);
        LocalDate today = LocalDate.now();

        assertThrows(BadRequestException.class, () -> service.getTotalCapacity("FAKE", null));
        assertThrows(BadRequestException.class, () -> service.getTotalCapacity("FAKE", today.minusDays(1)));
        assertThrows(BadRequestException.class, () -> service.getTotalCapacity("FAKE", today.plusDays(10)));
        assertEquals(0, fake.capacityCalls);
        assertTrue(fixture.capacities.findByPlant_IdOrderByDateAsc("FAKE").isEmpty());
    }

    @Test
    void plantaDesconocidaProduceNotFoundAntesDeValidarFecha() {
        PlantAppService service = newService();

        assertThrows(NotFoundException.class, () -> service.getPlant("NO-EXISTE"));
        assertThrows(NotFoundException.class, () -> service.getTotalCapacity("NO-EXISTE", null));
        assertThrows(NotFoundException.class,
                () -> service.notifyAssignment("NO-EXISTE", new PlantAssignmentNotice(1, LocalDate.now(), 1, 100)));
    }

    @Test
    void ventanaMovilConservaFechasExistentesYAnadeNuevas() throws Exception {
        LocalDate today = LocalDate.now();
        comprobarVentanaMovil(new TestPlasSBGateway(), today, 0.35, 0.40, 0.35);
        comprobarVentanaMovil(new TestContSocketGateway(), today, 0.30, 0.30, 0.30);
    }

    @Test
    void admiteUnaTerceraPlantaSinCambiarElServicio() {
        FakeGateway extra = new FakeGateway();
        PlantAppService service = withAdditionalGateway(extra);

        assertEquals(3, service.getPlants().size());
        assertEquals("Planta de prueba", service.getPlant("FAKE").getName());
        assertEquals(0.99, service.getTotalCapacity("FAKE", LocalDate.now()), 1e-9);
        assertEquals(1, extra.capacityCalls);
        assertEquals(0.99, fixture.capacities.findByPlant_IdAndDate("FAKE", LocalDate.now()).orElseThrow().getTotalTons(), 1e-9);
    }

    /** Simula un cambio de fecha llamando solo desde el test al método privado. */
    @SuppressWarnings("unchecked")
    private void comprobarVentanaMovil(RecyclingPlantGateway gateway, LocalDate today,
            double expectedTomorrow, double expectedDay10, double expectedDay11) throws Exception {
        Class<?> type = gateway.getClass();
        Field field = type.getDeclaredField("capacityByDate");
        field.setAccessible(true);
        Map<LocalDate, Double> capacities = (Map<LocalDate, Double>) field.get(gateway);

        assertEquals(10, capacities.size());
        assertEquals(expectedTomorrow, capacities.get(today.plusDays(1)), 1e-9);
        double tomorrowCapacity = capacities.get(today.plusDays(1));
        double day9Capacity = capacities.get(today.plusDays(9));

        Method sync = type.getDeclaredMethod("synchronizeWindow", LocalDate.class);
        sync.setAccessible(true);
        sync.invoke(gateway, today.plusDays(1));

        assertEquals(10, capacities.size());
        assertFalse(capacities.containsKey(today));
        assertEquals(tomorrowCapacity, capacities.get(today.plusDays(1)), 1e-9);
        assertEquals(day9Capacity, capacities.get(today.plusDays(9)), 1e-9);
        assertEquals(expectedDay10, capacities.get(today.plusDays(10)), 1e-9);

        sync.invoke(gateway, today.plusDays(2));
        assertEquals(10, capacities.size());
        assertFalse(capacities.containsKey(today.plusDays(1)));
        assertTrue(capacities.containsKey(today.plusDays(11)));
        assertEquals(day9Capacity, capacities.get(today.plusDays(9)), 1e-9);
        assertEquals(expectedDay11, capacities.get(today.plusDays(11)), 1e-9);
    }

    /** Gateway simulado solo para probar la ampliación y el orden de validaciones. */
    private static class FakeGateway implements RecyclingPlantGateway {
        private int capacityCalls;

        @Override
        public String getPlantId() {
            return "FAKE";
        }

        @Override
        public String getPlantName() {
            return "Planta de prueba";
        }

        @Override
        public double getCapacity(LocalDate date) {
            capacityCalls++;
            return 0.99;
        }

        @Override
        public void notifyAssignment(PlantAssignmentNotice notice) {
            // Sin efectos externos en la prueba.
        }
    }
}
