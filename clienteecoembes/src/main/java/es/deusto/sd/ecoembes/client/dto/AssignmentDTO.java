// Adaptación del contrato de P2 para el cliente, con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.dto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
public record AssignmentDTO(long id, String plantId, String plantName, LocalDate date,
        List<String> containerIds, int containerCount, int totalPackages, double totalTons,
        String assignedBy, LocalDateTime createdAt) {}
