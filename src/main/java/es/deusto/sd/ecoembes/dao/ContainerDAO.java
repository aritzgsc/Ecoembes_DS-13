// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.dao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.ecoembes.domain.Container;

public interface ContainerDAO extends JpaRepository<Container, String> {

    List<Container> findAllByOrderByIdAsc();

    List<Container> findByPostalCodeOrderByIdAsc(String postalCode);
}
