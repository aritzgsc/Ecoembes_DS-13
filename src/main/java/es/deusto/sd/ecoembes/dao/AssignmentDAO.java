// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.dao;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import es.deusto.sd.ecoembes.domain.Assignment;

public interface AssignmentDAO extends JpaRepository<Assignment, Long> {

    @Query("""
            select c.id from Assignment a join a.containers c
            where a.date = :date and c.id in :containerIds
            """)
    List<String> findAssignedContainerIds(@Param("date") LocalDate date,
            @Param("containerIds") List<String> containerIds);

    List<Assignment> findByPlant_IdOrderByIdAsc(String plantId);

    List<Assignment> findByPlant_IdAndDateOrderByIdAsc(String plantId, LocalDate date);

    List<Assignment> findByNotifiedFalseOrderByIdAsc();

    @Modifying
    @Transactional
    @Query("update Assignment a set a.notified = true where a.id = :id")
    void markNotified(@Param("id") long id);

    @Query("select coalesce(sum(a.totalTons), 0.0) from Assignment a where a.plant.id = :plantId and a.date = :date")
    double sumAssignedTons(@Param("plantId") String plantId, @Param("date") LocalDate date);
}
