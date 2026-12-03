// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb.facade;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import es.deusto.sd.plassb.dto.AssignmentNotice;
import es.deusto.sd.plassb.dto.CapacityResponse;
import es.deusto.sd.plassb.service.PlasSBPlantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

@RestController
@RequestMapping("/api")
public class PlasSBFacade {

    private final PlasSBPlantService service;

    public PlasSBFacade(PlasSBPlantService service) {
        this.service = service;
    }

    @GetMapping("/capacity/{date}")
    @Operation(summary = "Consultar capacidad total", description = "Desde hoy hasta hoy + 9, fecha ISO.")
    @ApiResponse(responseCode = "200", description = "Capacidad total declarada en toneladas")
    @ApiResponse(responseCode = "400", description = "Fecha inválida")
    public CapacityResponse getCapacity(@PathVariable("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getCapacity(date);
    }

    @PostMapping("/assignments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Registrar notificación", description = "Repetir el mismo identificador y contenido es idempotente.")
    @ApiResponse(responseCode = "204", description = "Notificación registrada o ya recibida")
    @ApiResponse(responseCode = "400", description = "Notificación inválida")
    @ApiResponse(responseCode = "409", description = "El identificador existe con otros datos")
    public void receiveAssignment(@RequestBody AssignmentNotice notice) {
        service.receiveAssignment(notice);
    }
}
