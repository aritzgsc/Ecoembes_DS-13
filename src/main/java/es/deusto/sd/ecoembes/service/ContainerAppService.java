// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import es.deusto.sd.ecoembes.dao.ContainerDAO;
import es.deusto.sd.ecoembes.domain.Container;
import es.deusto.sd.ecoembes.domain.ContainerReading;
import es.deusto.sd.ecoembes.domain.FillLevel;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.ConflictException;
import es.deusto.sd.ecoembes.exception.NotFoundException;

/** Gestiona los contenedores y sus lecturas persistidas. */
@Service
public class ContainerAppService {

    private final ContainerDAO containerDao;

    public ContainerAppService(ContainerDAO containerDao) {
        this.containerDao = containerDao;
    }

    /** Devuelve los contenedores ordenados por identificador. */
    public synchronized List<Container> getAllContainers() {
        return containerDao.findAllByOrderByIdAsc();
    }

    /** Da de alta un contenedor vacío, sin inventar una primera lectura. */
    public synchronized Container createContainer(String id, String address, String postalCode, int capacity) {
        if (id == null || id.isBlank() || id.length() > 255 || address == null || address.isBlank()
                || address.length() > 500
                || !validPostalCode(postalCode) || capacity <= 0) {
            throw new BadRequestException("Identificador, dirección, código postal o capacidad incorrectos.");
        }
        if (containerDao.existsById(id)) {
            throw new ConflictException("Ya existe el contenedor " + id + ".");
        }
        Container container = new Container(id, address, postalCode, capacity);
        return containerDao.saveAndFlush(container);
    }

    /** Busca un contenedor por id o lanza 404 si no existe. */
    public synchronized Container getContainer(String id) {
        return containerDao.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el contenedor " + id + "."));
    }

    /** Registra la primera lectura de hoy, calculando el nivel sin recibirlo del sensor. */
    public synchronized ContainerReading registerReading(String containerId, Integer packageCount) {
        Container container = getContainer(containerId); // 404 antes de validar contenido.

        if (packageCount == null || packageCount < 0 || packageCount > container.getCapacity()) {
            throw new BadRequestException("Cantidad de envases incorrecta.");
        }

        FillLevel level = FillLevel.fromRatio(packageCount, container.getCapacity());
        ContainerReading reading = new ContainerReading(LocalDate.now(), packageCount, level);

        container.addReading(reading); // 409 si ya hay una medición para hoy.
        containerDao.saveAndFlush(container);
        return reading;
    }

    /** Consulta el historial por intervalo inclusivo y ordenado por fecha. */
    public synchronized List<ContainerReading> getReadings(String containerId, LocalDate from, LocalDate to) {
        Container container = getContainer(containerId); // 404 tiene prioridad.
        if (from == null || to == null || from.isAfter(to)) {
            throw new BadRequestException("El intervalo de fechas no es válido.");
        }
        return container.getReadingsBetween(from, to);
    }

    /** Devuelve los contenedores de la zona con alguna medición hasta date. */
    public synchronized List<Container> getContainersByZone(String postalCode, LocalDate date) {
        if (!validPostalCode(postalCode) || date == null) {
            throw new BadRequestException("Código postal o fecha incorrectos.");
        }
        return containerDao.findByPostalCodeOrderByIdAsc(postalCode).stream()
                .filter(c -> c.getReadingAt(date).isPresent())
                .toList();
    }

    private boolean validPostalCode(String postalCode) {
        return postalCode != null && postalCode.matches("[0-9]{5}");
    }

}
