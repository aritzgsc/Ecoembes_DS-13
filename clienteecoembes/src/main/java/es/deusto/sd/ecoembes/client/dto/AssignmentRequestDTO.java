// Adaptación del contrato de P2 para el cliente, con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.dto;
import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
public record AssignmentRequestDTO(@JsonFormat(shape = JsonFormat.Shape.STRING) LocalDate date, List<String> containerIds) {}
