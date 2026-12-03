// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.ecoembes.domain.PlantCapacityRecord;

public interface PlantCapacityDAO extends JpaRepository<PlantCapacityRecord, Long> {

    List<PlantCapacityRecord> findByPlant_IdOrderByDateAsc(String plantId);

    Optional<PlantCapacityRecord> findByPlant_IdAndDate(String plantId, LocalDate date);
}
