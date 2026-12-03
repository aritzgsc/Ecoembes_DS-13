// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.external;

import java.time.LocalDate;

/** Contrato común para consultar y notificar a una planta externa. */
public interface RecyclingPlantGateway {

    String getPlantId();

    String getPlantName();

    double getCapacity(LocalDate date);

    void notifyAssignment(PlantAssignmentNotice notice);
}
