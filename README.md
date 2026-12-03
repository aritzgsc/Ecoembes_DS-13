# Ecoembes

**Sistema de gestión de contenedores y plantas de reciclaje**  
*Diseño de Software · Universidad de Deusto · Grupo 13*

Ecoembes es un servidor basado en **Java y Spring Boot** que proporciona una API REST para gestionar contenedores inteligentes, consultar sus lecturas de llenado y coordinar la asignación de residuos a plantas de reciclaje según la capacidad disponible.

El desarrollo se organiza en prototipos incrementales. El **Prototipo 1** establece el diseño del servidor, su API y la simulación de los sistemas externos. El **Prototipo 2** conserva esa base e incorpora persistencia de los datos de negocio y comunicaciones reales con dos servidores de planta independientes: PlasSB y ContSocket.

[**Arquitectura de P2 y decisiones de diseño**](docs/P2-CAMBIOS.md) · [**Diagramas UML**](#diseño-uml) · [**API REST**](docs/ARCHITECTURE.md#api-rest) · [**Ejecución local**](#ejecución-local)

> **Estado del Prototipo 2:** once operaciones REST en Ecoembes, dos operaciones REST en PlasSB y un protocolo TCP en ContSocket. La persistencia y las integraciones están incorporadas; las evidencias y la memoria definitiva de P2 se incorporarán al cerrar la entrega.
>
> **Referencia de P1:** en las ejecuciones registradas el 11/11/2026 se superaron 63 pruebas JUnit, 72 escenarios HTTP y 38 peticiones desde Swagger UI (39 capturas, incluida la vista general). [Consultar las evidencias de P1](docs/evidencias/swagger/README.md).

## Funcionalidades

El Prototipo 2 mantiene y amplía las funcionalidades de P1:

- **Autenticación del personal:** inicio y cierre de sesión mediante correo electrónico, contraseña y token. Los empleados se almacenan en H2 y las contraseñas se comprueban con BCrypt. Las sesiones siguen en memoria y se invalidan al cerrar sesión o reiniciar el servidor.
- **Gestión de contenedores:** registro y listado de contenedores con su ubicación y capacidad. Los datos se conservan tras reiniciar Ecoembes.
- **Lecturas de sensores:** recepción diaria de la cantidad estimada de envases. Ecoembes calcula el nivel de llenado (`GREEN`, `ORANGE` o `RED`) y conserva las lecturas en H2, con un máximo de una por contenedor y día.
- **Consultas de información:** historial por intervalo de fechas y estado de los contenedores agrupados por zona postal.
- **Gestión de plantas:** consulta real de capacidad mediante HTTP o TCP, con histórico persistente de las capacidades declaradas y cálculo de la capacidad disponible.
- **Asignaciones y auditoría:** selección de contenedores, validación de capacidad, prevención de asignaciones duplicadas y registro persistente del empleado responsable.
- **Notificaciones a las plantas:** entrega posterior al registro de la asignación, con confirmación y reintento de avisos pendientes.
- **Integraciones extensibles:** una interfaz común y una factoría seleccionan el gateway correspondiente a cada planta, sin exponer los detalles de transporte a los servicios de aplicación.

## Arquitectura del sistema

Los tres servidores se ejecutan como proyectos Gradle independientes. Ecoembes mantiene la información de negocio y coordina las operaciones; las plantas proporcionan su capacidad total y reciben avisos de asignación.

```mermaid
flowchart LR
    Personal[Personal de Ecoembes] -->|REST| Eco[Ecoembes :8080]
    Sensor[Sensores] -->|REST| Eco
    Eco --- EDB[(H2 Ecoembes)]
    Eco -->|HTTP / JSON| Plas[PlasSB :8081]
    Plas --- PDB[(H2 PlasSB)]
    Eco -->|TCP| Cont[ContSocket :8082]
    Cont --- Mem[Estado en memoria]
```

| Servidor | Responsabilidad | Almacenamiento |
| --- | --- | --- |
| **Ecoembes** | API del personal y sensores; capacidades, asignaciones y auditoría. | H2 para datos de negocio; sesiones en memoria. |
| **PlasSB** | API REST de capacidad y recepción de asignaciones. | H2 independiente. |
| **ContSocket** | Consulta de capacidad y recepción de asignaciones mediante sockets TCP. | Memoria del proceso. |

La evolución de los paquetes, las reglas de persistencia y los contratos externos se describen en la **[documentación de P2](docs/P2-CAMBIOS.md)**. La [arquitectura de P1](docs/ARCHITECTURE.md) se conserva como referencia del diseño de partida.

## Diseño UML

El diseño de partida de P1 se documentó con un diagrama de clases y cuatro diagramas de secuencia. **Todos los SVG se pueden visualizar directamente en la [documentación de arquitectura](docs/ARCHITECTURE.md#diagramas-uml)**, sin descargar archivos.

El diagrama de clases actualizado y el diagrama de secuencia detallado de la consulta de capacidad de P2 se incorporarán con la memoria de esta entrega, mediante las exportaciones SVG y PNG de Visual Paradigm y sus modelos editables (.vpp).

| Diagrama | Visualización y archivos |
| --- | --- |
| **Diagrama de clases de P1** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagrama-de-clases) · [SVG](docs/diagramas/svg/Diagrama%20de%20Clases.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Clases.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Clases.vpp) |
| **SD-01 · Sesión y contenedores** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.vpp) |
| **SD-02 · Capacidad y asignación** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.vpp) |
| **SD-03 · Cierre de sesión** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.vpp) |
| **SD-04 · Lectura de sensor** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.vpp) |

Los archivos fuente de Visual Paradigm se conservan en [`docs/visual-paradigm/`](docs/visual-paradigm/).

## Tecnologías

| Área | Tecnología |
| --- | --- |
| Lenguaje | **Java 21** |
| Framework | **Spring Boot 4.1.2** |
| API REST | Spring Web MVC |
| Persistencia | Spring Data JPA / Hibernate · H2 en disco |
| Comunicación entre servidores | HTTP/JSON (`RestClient`) · sockets TCP (Java) |
| Validación | Jakarta Validation |
| Documentación de API | Springdoc OpenAPI / Swagger UI |
| Gestión de contraseñas | BCrypt (`spring-security-crypto`) |
| Construcción | **Gradle 9.8.2**, mediante Gradle Wrapper |
| Pruebas | JUnit Platform · Mockito · PowerShell |
| Modelado UML | Visual Paradigm 18.1 |

## Ejecución local

**Requisitos:** JDK 21 y conexión a Internet para la primera descarga de dependencias. No es necesario instalar Gradle por separado.

Arrancar cada servidor en una terminal independiente, desde la raíz del repositorio. Primero las plantas y después Ecoembes.

**Windows (PowerShell)**

Terminal 1 · ContSocket:

```powershell
cd contsocket
.\gradlew.bat run
```

Terminal 2 · PlasSB:

```powershell
cd plassb
.\gradlew.bat bootRun
```

Terminal 3 · Ecoembes:

```powershell
.\gradlew.bat bootRun
```

**Linux / macOS:** mismos directorios y tareas, utilizando `./gradlew` en lugar de `.\gradlew.bat`.

Una vez iniciados los procesos:

| Servicio | Dirección |
| --- | --- |
| Ecoembes · HTTP | http://localhost:8080 |
| Ecoembes · Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Ecoembes · OpenAPI | http://localhost:8080/v3/api-docs |
| PlasSB · HTTP | http://localhost:8081 |
| PlasSB · Swagger UI | http://localhost:8081/swagger-ui/index.html |
| PlasSB · OpenAPI | http://localhost:8081/v3/api-docs |
| ContSocket · TCP | `127.0.0.1:8082` |

> La ruta `/` de los servidores HTTP puede devolver `404` porque no existe una página de inicio. ContSocket no ofrece HTTP ni Swagger: se prueba con un cliente TCP.

Las direcciones, los puertos y los parámetros de conexión se definen en los respectivos archivos `application.properties`. Por defecto, Ecoembes y PlasSB crean sus bases en `data/ecoembes.mv.db` y `plassb/data/plassb.mv.db`, respectivamente, si se ejecutan desde los directorios indicados.

**Datos de demostración:** `ana.garcia@ecoembes.es` / `ana123` (cuenta ficticia local). La inicialización añade los ejemplos ausentes sin sobrescribir los datos existentes. Reiniciar ya no equivale a restablecer las bases de datos.

## Pruebas y validación

Para compilar Ecoembes y ejecutar las pruebas JUnit, desde la raíz y con los servidores detenidos:

```powershell
.\gradlew.bat clean build
```

Para compilar las plantas:

```powershell
Push-Location plassb
.\gradlew.bat clean build
Pop-Location
Push-Location contsocket
.\gradlew.bat clean build
Pop-Location
```

Las pruebas JUnit de Ecoembes incluyen los casos de P1 adaptados a la persistencia, comprobaciones JPA, validación del orden de las operaciones de asignación y recuperación de notificaciones pendientes tras un fallo de comunicación. El informe se genera en `build/reports/tests/test/index.html`.

Con los tres servidores arrancados y bases de demostración, ejecutar desde la raíz:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\docs\validacion\Validar-P2.ps1
```

El [script de P2](docs/validacion/Validar-P2.ps1) comprueba autenticación, lecturas, consultas, comunicación con las dos plantas, asignaciones e idempotencia. Crea datos nuevos y modifica las bases locales; necesita capacidad disponible en ContSocket para la fecha de ejecución. La recepción de la asignación se contrasta con su identificador en la consola de ContSocket.

El script se distribuye con codificación UTF-8 con BOM para conservar los caracteres acentuados también en Windows PowerShell 5.1.

La [batería HTTP de P1](docs/validacion/validar_api.mjs) se conserva como referencia histórica. Fue diseñada para el estado inicial en memoria de P1 y no debe considerarse una prueba de integración de P2 sin adaptación.

## Estructura del proyecto

```text
.
├── src/                  # Servidor Ecoembes
│   ├── main/java/es/deusto/sd/ecoembes/
│   │   ├── facade/       # API REST
│   │   ├── service/      # Casos de uso y notificaciones
│   │   ├── dto/          # Datos de entrada y salida
│   │   ├── domain/       # Modelo de dominio
│   │   ├── dao/          # Acceso a datos con JPA
│   │   ├── state/        # Sesiones en memoria
│   │   ├── external/     # Factoría y gateways HTTP/TCP
│   │   └── exception/    # Errores y respuestas HTTP
│   └── test/             # Pruebas automatizadas de Ecoembes
├── plassb/               # Servidor REST y persistencia propia
├── contsocket/           # Servidor TCP en memoria
├── docs/                 # Arquitectura, UML, validación y evidencias
└── gradle/               # Gradle Wrapper de Ecoembes
```

## Alcance del Prototipo 2

P2 incorpora la persistencia de los datos de negocio, los servidores externos y su integración real. La interfaz gráfica del personal y sus patrones de diseño se reservan para P3. Las sesiones de Ecoembes y el estado de ContSocket son deliberadamente volátiles. El prototipo se ejecuta en una instancia local de cada servidor; no pretende ofrecer garantías de concurrencia distribuida ni entrega exactamente una vez.

## Documentación y evidencias

**Prototipo 2**

- [Arquitectura, evolución y contratos de integración](docs/P2-CAMBIOS.md).
- [Script de validación de los tres servidores](docs/validacion/Validar-P2.ps1).
- La memoria, los modelos UML actualizados y las evidencias definitivas de P2 se incorporarán con el cierre de la entrega.

**Prototipo 1 · Referencia histórica**

- [Memoria técnica del Prototipo 1 (PDF)](docs/entrega/Ecoembes%20-%20P1%20-%20Grupo%2013.pdf).
- [Arquitectura y diagramas UML](docs/ARCHITECTURE.md).
- [Índice de evidencias de Swagger UI](docs/evidencias/swagger/README.md) y [registro de ejecuciones](docs/evidencias/swagger/resultados_ui.json).
- [Resultados de los 72 escenarios HTTP](docs/evidencias/http/resultados.json) y [script de validación](docs/validacion/validar_api.mjs).
- [Resumen de JUnit](docs/evidencias/pruebas/resumen_junit.json) y [registro de compilación Gradle](docs/evidencias/pruebas/gradle_clean_build.txt).
- [Especificación OpenAPI exportada](docs/evidencias/http/openapi.json).

Los resultados históricos de P1 enlazados corresponden a ejecuciones registradas el **11/11/2026**; las capturas de Swagger ilustran respuestas obtenidas en esa fecha. Los ejemplos de fechas de las peticiones deben adaptarse al día de ejecución cuando exista una ventana temporal de diez días.

Los fragmentos nuevos o adaptados con ayuda de ChatGPT se identifican en el código. La reflexión sobre su uso se incorporará en la documentación de la entrega.
