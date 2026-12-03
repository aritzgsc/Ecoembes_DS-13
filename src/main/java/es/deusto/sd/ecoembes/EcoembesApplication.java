// Adaptación para el Prototipo 2 generada con ayuda de ChatGPT.
package es.deusto.sd.ecoembes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

/** Punto de entrada del servidor Ecoembes. */
@SpringBootApplication
@EnableScheduling
@OpenAPIDefinition(info = @Info(
        title = "API Servidor Ecoembes",
        version = "2.0",
        description = "Once operaciones REST. Datos de negocio en H2, sesiones en memoria y plantas externas integradas."))
public class EcoembesApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcoembesApplication.class, args);
    }
}
