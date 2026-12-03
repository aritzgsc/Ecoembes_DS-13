// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import es.deusto.sd.ecoembes.dao.PlantCapacityDAO;
import es.deusto.sd.ecoembes.dao.RecyclingPlantDAO;
import es.deusto.sd.ecoembes.domain.PlantCapacityRecord;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.NotFoundException;
import es.deusto.sd.ecoembes.external.PlantAssignmentNotice;
import es.deusto.sd.ecoembes.external.RecyclingPlantGateway;

/** Consulta la planta y conserva en disco la última capacidad declarada para cada fecha. */
@Service
public class PlantAppService {

    private final RecyclingPlantDAO plantDao;
    private final PlantCapacityDAO capacityDao;
    private final List<RecyclingPlantGateway> gateways;

    public PlantAppService(RecyclingPlantDAO plantDao, PlantCapacityDAO capacityDao,
            List<RecyclingPlantGateway> gateways) {
        this.plantDao = plantDao;
        this.capacityDao = capacityDao;
        this.gateways = List.copyOf(gateways);
    }

    public List<RecyclingPlant> getPlants() {
        return plantDao.findAllByOrderByIdDesc();
    }

    public RecyclingPlant getPlant(String plantId) {
        return plantDao.findById(plantId)
                .orElseThrow(() -> new NotFoundException("No existe la planta: " + plantId));
    }

    public synchronized double getTotalCapacity(String plantId, LocalDate date) {
        RecyclingPlant plant = getPlant(plantId);
        LocalDate today = LocalDate.now();
        if (date == null || date.isBefore(today) || date.isAfter(today.plusDays(9))) {
            throw new BadRequestException("La fecha debe estar entre hoy y los próximos nueve días.");
        }

        double totalTons = gatewayFor(plantId).getCapacity(date);
        PlantCapacityRecord record = capacityDao.findByPlant_IdAndDate(plantId, date)
                .orElseGet(() -> new PlantCapacityRecord(plant, date, totalTons));
        record.updateTotal(totalTons);
        capacityDao.saveAndFlush(record);
        return totalTons;
    }

    public void notifyAssignment(String plantId, PlantAssignmentNotice notice) {
        gatewayFor(plantId).notifyAssignment(notice);
    }

    private RecyclingPlantGateway gatewayFor(String plantId) {
        return gateways.stream()
                .filter(gateway -> gateway.getPlantId().equals(plantId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No existe un gateway para la planta: " + plantId));
    }
}
