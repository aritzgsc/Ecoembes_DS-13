// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb.dao;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.plassb.domain.CapacityDay;

public interface CapacityDayDAO extends JpaRepository<CapacityDay, LocalDate> {
}
