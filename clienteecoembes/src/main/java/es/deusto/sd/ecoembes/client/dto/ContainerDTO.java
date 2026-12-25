// Adaptación del contrato de P2 para el cliente, con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.dto;
import java.time.LocalDate;
public record ContainerDTO(String id, String address, String postalCode, int capacity,
        Integer packageCount, String fillLevel, Double estimatedTons, LocalDate readingDate) {}
