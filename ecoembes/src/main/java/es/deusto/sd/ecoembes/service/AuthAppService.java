// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import es.deusto.sd.ecoembes.dao.EmployeeDAO;
import es.deusto.sd.ecoembes.domain.Employee;
import es.deusto.sd.ecoembes.exception.BadRequestException;
import es.deusto.sd.ecoembes.exception.UnauthorizedException;
import es.deusto.sd.ecoembes.state.ServerState;

/** Gestiona la autenticación del personal y el ciclo de vida de sus sesiones. */
@Service
public class AuthAppService {

    private final ServerState serverState;
    private final EmployeeDAO employeeDao;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthAppService(ServerState serverState, EmployeeDAO employeeDao) {
        this.serverState = serverState;
        this.employeeDao = employeeDao;
    }

    /** Comprueba las credenciales y devuelve el token de una nueva sesión. */
    public long login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new BadRequestException("El correo y la contraseña son obligatorios.");
        }

        Employee employee = employeeDao.findByEmailIgnoreCase(email)
                .filter(candidate -> encoder.matches(password, candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Correo o contraseña incorrectos."));
        return serverState.addSession(employee);
    }

    /** Cierra una sesión; si el token no existe, rechaza la operación. */
    public void logout(long token) {
        if (!serverState.removeSession(token)) {
            throw new UnauthorizedException("El token no está activo.");
        }
    }

    /** Devuelve el empleado autenticado o rechaza el token recibido. */
    public Employee validateToken(long token) {
        return serverState.getEmployee(token)
                .orElseThrow(() -> new UnauthorizedException("El token no está activo."));
    }
}
