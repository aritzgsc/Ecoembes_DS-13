// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb.service;

import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import es.deusto.sd.plassb.dao.CapacityDayDAO;
import es.deusto.sd.plassb.dao.ReceivedAssignmentDAO;
import es.deusto.sd.plassb.domain.CapacityDay;
import es.deusto.sd.plassb.domain.ReceivedAssignment;
import es.deusto.sd.plassb.dto.AssignmentNotice;
import es.deusto.sd.plassb.dto.CapacityResponse;

@Service
public class PlasSBPlantService {

    private static final Logger LOG = LoggerFactory.getLogger(PlasSBPlantService.class);
    private static final double[] PROFILE = {0.40, 0.35, 0.50, 0.45, 0.30, 0.20, 0.00, 0.40, 0.45, 0.50};
    private final CapacityDayDAO capacityDayDao;
    private final ReceivedAssignmentDAO assignmentDao;

    public PlasSBPlantService(CapacityDayDAO capacityDayDao, ReceivedAssignmentDAO assignmentDao) {
        this.capacityDayDao = capacityDayDao;
        this.assignmentDao = assignmentDao;
    }

    public synchronized CapacityResponse getCapacity(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today) || date.isAfter(today.plusDays(9))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha fuera de la ventana de diez días.");
        }
        CapacityDay day = capacityDayDao.findById(date).orElseGet(() -> capacityDayDao.saveAndFlush(
                new CapacityDay(date, PROFILE[Math.floorMod(date.toEpochDay(), PROFILE.length)])));
        LOG.info("Capacidad del {}: {} t", date, day.getTotalTons());
        return new CapacityResponse(date, day.getTotalTons());
    }

    public synchronized void receiveAssignment(AssignmentNotice notice) {
        if (notice.assignmentId() == null || notice.assignmentId() <= 0 || notice.date() == null
                || notice.containerCount() == null || notice.containerCount() <= 0
                || notice.packageCount() == null || notice.packageCount() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Notificación de asignación incorrecta.");
        }

        var previous = assignmentDao.findById(notice.assignmentId());
        if (previous.isPresent()) {
            if (!previous.get().toNotice().equals(notice)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El identificador ya tiene otros datos.");
            }
            return;
        }
        assignmentDao.saveAndFlush(new ReceivedAssignment(notice));
        LOG.info("Asignación {} recibida para {}: {} contenedores, {} envases.",
                notice.assignmentId(), notice.date(), notice.containerCount(), notice.packageCount());
    }
}
