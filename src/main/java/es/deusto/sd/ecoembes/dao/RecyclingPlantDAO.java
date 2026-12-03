// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.dao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.ecoembes.domain.RecyclingPlant;

public interface RecyclingPlantDAO extends JpaRepository<RecyclingPlant, String> {

    List<RecyclingPlant> findAllByOrderByIdDesc();
}
