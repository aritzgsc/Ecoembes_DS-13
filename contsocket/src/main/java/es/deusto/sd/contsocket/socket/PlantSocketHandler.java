// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.contsocket.socket;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import es.deusto.sd.contsocket.domain.AssignmentNotice;
import es.deusto.sd.contsocket.service.ContSocketPlantService;

/** Interpreta mensajes de texto y convierte errores de entrada en respuestas del protocolo. */
public class PlantSocketHandler {

    private final ContSocketPlantService service;

    public PlantSocketHandler(ContSocketPlantService service) {
        this.service = service;
    }

    public String handle(String request) {
        String[] parts = request.split("\\|", -1);
        try {
            return switch (parts[0]) {
                case "CAPACITY" -> capacity(parts);
                case "ASSIGNMENT" -> assignment(parts);
                default -> "ERROR|BAD_REQUEST";
            };
        } catch (IllegalArgumentException | DateTimeParseException exception) {
            return "ERROR|BAD_REQUEST";
        }
    }

    private String capacity(String[] parts) {
        if (parts.length != 2) {
            return "ERROR|BAD_REQUEST";
        }
        LocalDate date = LocalDate.parse(parts[1]);
        return "OK|" + date + "|" + service.getCapacity(date);
    }

    private String assignment(String[] parts) {
        if (parts.length != 5) {
            return "ERROR|BAD_REQUEST";
        }
        var notice = new AssignmentNotice(Long.parseLong(parts[1]), LocalDate.parse(parts[2]),
                Integer.parseInt(parts[3]), Integer.parseInt(parts[4]));
        return service.receiveAssignment(notice) ? "OK|" + notice.assignmentId() : "ERROR|CONFLICT";
    }
}
