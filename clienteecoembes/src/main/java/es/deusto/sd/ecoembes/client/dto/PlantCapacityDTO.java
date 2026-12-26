// Adaptación del contrato de P2 para el cliente, con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.dto;
import java.time.LocalDate;
public record PlantCapacityDTO(String plantId, String plantName, LocalDate date,
        double totalTons, double assignedTons, double availableTons) {}
