// Código para el Prototipo 2 generado con ayuda de ChatGPT.
package es.deusto.sd.plassb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "API PlasSB Ltd.", version = "2.0"))
public class PlasSBApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlasSBApplication.class, args);
    }
}
