// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.contsocket.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import es.deusto.sd.contsocket.domain.AssignmentNotice;

public class ContSocketPlantService {

    private static final System.Logger LOG = System.getLogger(ContSocketPlantService.class.getName());
    private static final double[] PROFILE = {0.30, 0.30, 0.25, 0.35, 0.40, 0.45, 0.30, 0.20, 0.25, 0.30};
    private final Map<LocalDate, Double> capacities = new HashMap<>();
    private final Map<Long, AssignmentNotice> assignments = new HashMap<>();

    public synchronized double getCapacity(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today) || date.isAfter(today.plusDays(9))) {
            throw new IllegalArgumentException("Fecha fuera de ventana");
        }
        capacities.keySet().removeIf(previous -> previous.isBefore(today));
        double tons = capacities.computeIfAbsent(date, value ->
                PROFILE[Math.floorMod(value.toEpochDay(), PROFILE.length)]);
        LOG.log(System.Logger.Level.INFO, "Capacidad del {0}: {1} t", date, tons);
        return tons;
    }

    /** Devuelve true al recibir el aviso por primera vez o al confirmar una repetición idéntica. */
    public synchronized boolean receiveAssignment(AssignmentNotice notice) {
        if (notice.assignmentId() <= 0 || notice.containerCount() <= 0 || notice.packageCount() < 0) {
            throw new IllegalArgumentException("Notificación no válida");
        }
        AssignmentNotice existing = assignments.putIfAbsent(notice.assignmentId(), notice);
        if (existing != null) {
            return existing.equals(notice);
        }
        LOG.log(System.Logger.Level.INFO, "Asignación {0} recibida para {1}: {2} contenedores, {3} envases",
                notice.assignmentId(), notice.date(), notice.containerCount(), notice.packageCount());
        return true;
    }
}
