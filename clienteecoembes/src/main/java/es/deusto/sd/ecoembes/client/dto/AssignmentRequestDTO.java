// Adaptación del contrato de P2 para el cliente, con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.dto;
import java.time.LocalDate;
import java.util.List;
public record AssignmentRequestDTO(LocalDate date, List<String> containerIds) {}
