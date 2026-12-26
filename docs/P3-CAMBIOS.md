# Prototipo 3 · Ampliación del cliente

## Punto de partida y alcance

Se parte de la revisión P2 b08d426. Los proyectos ecoembes/, plassb/ y contsocket/ se conservan; el nuevo proyecto independiente es clienteecoembes/. No se añade acceso a BBDD, lógica de negocio o comunicación directa con plantas en el cliente.

La separación se sigue del ejemplo **3.7 - Controller & Service Proxy**, del profesor, especialmente diapositivas 7–17 y 22–29. Consultar [ALUD: ejemplos de patrones cliente](https://alud.deusto.es/mod/url/view.php?id=1413428), [notación de secuencia](https://alud.deusto.es/mod/url/view.php?id=1413432) y [pautas de diseño](https://alud.deusto.es/mod/url/view.php?id=1413420). Lectura de la entrega: [enunciado P3](https://alud.deusto.es/mod/assign/view.php?id=1413414).

## Organización

- controller.WebClientController: recibe los formularios y peticiones del navegador, obtiene el token de su HttpSession, invoca la interfaz del proxy y prepara las vistas Thymeleaf mediante Model. El controller no conoce URLs de servidor ni transforma JSON.
- proxy.IEcoembesServiceProxy: un contrato Java con las operaciones que necesita el personal.
- proxy.RestTemplateServiceProxy: única implementación del contrato; conoce los endpoints del servidor, serializa y deserializa DTO, interpreta el estado HTTP y traduce los errores a ServiceProxyException. No contiene vistas.
- dto: los registros Java que representan el JSON de P2. El cliente no depende del JAR ni de las entidades JPA del servidor; por ejemplo, el estado de llenado se recibe como texto. Los DTO sí coinciden en los datos.
- src/main/resources/templates: formularios y resultados de login, peticiones, consultas y asignaciones. HTML/CSS y Thymeleaf, sin servicios adicionales.

Las vistas muestran información entregada por Ecoembes. Por ejemplo, la capacidad disponible la calcula P2; aunque la selección web deshabilita contenedores sin lectura y sugiere la capacidad, el servidor conserva todas las validaciones. Cuando recibe 401, el controller invalida la sesión local y vuelve al login. Una asignación con 201 significa que quedó registrada; no equivale por sí sola a confirmación del aviso externo.

## Puertos y ejecución

Los tres servidores conservan sus puertos 8080, 8081 y 8082. El cliente web escucha en 127.0.0.1:8083 y su Service Proxy usa el servidor 8080. Ajustar api.base.url en la configuración del cliente si se cambia el puerto.

Desde PowerShell, en la raíz y con Java 21 JDK (no solamente JRE):

    foreach ($p in @('ecoembes','plassb','contsocket','clienteecoembes')) {
        Push-Location $p
        try {
            .\gradlew.bat clean build --no-daemon
            if ($LASTEXITCODE -ne 0) { throw "Error compilando $p" }
        }
        finally { Pop-Location }
    }

En cuatro terminales distintas, en orden:

1. cd plassb; .\gradlew.bat bootRun
2. cd contsocket; .\gradlew.bat run
3. cd ecoembes; .\gradlew.bat bootRun
4. cd clienteecoembes; .\gradlew.bat bootRun

Navegador: http://127.0.0.1:8083/ . Datos ficticios que ya cargaba P2: ana.garcia@ecoembes.es / ana123. La interfaz del sensor permanece en el [Swagger UI de Ecoembes](http://127.0.0.1:8080/swagger-ui/index.html).

## Demo de revisión presencial (20 minutos)

1. Presentar los cambios UML y la secuencia completa de asignación (el servidor y sus DAO responden a la operación coordinada en el cliente).
2. Iniciar sesión en la web. Dar de alta un contenedor nuevo, por ejemplo CONT-DEMO-P3-A, CP 48009 y capacidad 1000 envases.
3. En Swagger, ejecutar **POST /api/containers/{containerId}/readings** sobre el contenedor, con {"packageCount":100}. No introducir este valor en la web del personal. Repetir con un segundo contenedor si se necesita una selección sin asignaciones previas.
4. Consultar zona 48009 y fecha de hoy. Verificar los resultados. Comprobar histórico si interesa.
5. Consultar capacidad de una planta y fecha; elegir una con suficiente capacidad disponible.
6. En asignaciones, seleccionar varios contenedores. Verificar el número de contenedores, envases y toneladas del resultado y que el servidor rechaza la repetición o la falta de capacidad. La BBDD registra el resultado antes del aviso de P2; esperar algunos segundos y mostrar en consola de la planta el aviso con cantidades.
7. Cerrar sesión. Comprobar que volvió al login; la sesión del servidor queda invalidada.

La alta por email y la alerta de saturación figuran como opcionales en el enunciado; no se han añadido para no introducir una integración innecesaria ni solicitar credenciales. La BBDD de demostración ya incluye 3 empleados y 10 contenedores. No borrar archivos de datos existentes al probar: usar una copia local.

## Verificación

Las pruebas JUnit del cliente comprueban la coordinación de la sesión, la construcción de las peticiones y la conversión de datos. Ejecutar docs/validacion/Validar-P3.ps1 con las 4 aplicaciones arrancadas, en una copia de demo. Este script crea dos contenedores para ser repetible; no borra datos. Después comprobar en consola la notificación externa. La validación no sustituye la demo presencial del equipo.

Para editar los VPP manualmente, emplear las previsualizaciones SVG que acompañan al paquete de trabajo. Revisar nombres, tipos y flechas con el código final antes de incluir los diagramas del equipo.

## Uso de IA

La reflexión sobre el uso de IA se describirá en la memoria final.
