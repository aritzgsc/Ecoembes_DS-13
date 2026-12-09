// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.time.LocalDate;

/** Datos que necesita la planta para registrar una notificación. */
public record PlantAssignmentNotice(long assignmentId, LocalDate date, int containerCount, int packageCount) {
}
