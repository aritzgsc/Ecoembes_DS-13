// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import es.deusto.sd.ecoembes.dao.AssignmentDAO;
import es.deusto.sd.ecoembes.domain.Assignment;
import es.deusto.sd.ecoembes.exception.PlantCommunicationException;
import es.deusto.sd.ecoembes.external.PlantAssignmentNotice;

/** Entrega solo asignaciones confirmadas en H2 y reintenta las que siguen pendientes. */
@Service
@ConditionalOnProperty(name = "ecoembes.notifications.enabled", matchIfMissing = true)
public class AssignmentNotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(AssignmentNotificationService.class);
    private final AssignmentDAO assignmentDao;
    private final PlantAppService plantAppService;

    public AssignmentNotificationService(AssignmentDAO assignmentDao, PlantAppService plantAppService) {
        this.assignmentDao = assignmentDao;
        this.plantAppService = plantAppService;
    }

    @Scheduled(fixedDelayString = "${ecoembes.notifications.retry-delay-ms:5000}")
    public void deliverPending() {
        for (Assignment assignment : assignmentDao.findByNotifiedFalseOrderByIdAsc()) {
            try {
                plantAppService.notifyAssignment(assignment.getPlant().getId(),
                        new PlantAssignmentNotice(assignment.getId(), assignment.getDate(),
                                assignment.getContainers().size(), assignment.getTotalPackages()));
                assignmentDao.markNotified(assignment.getId());
                LOG.info("Aviso de asignación {} confirmado por {}", assignment.getId(), assignment.getPlant().getId());
            } catch (PlantCommunicationException | TransientDataAccessException exception) {
                LOG.warn("Asignación {} pendiente de notificar: {}", assignment.getId(), exception.getMessage());
            }
        }
    }
}
