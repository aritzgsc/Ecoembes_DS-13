# Ecoembes

> **Prototipo 3:** se conserva P2 y se añade el cliente web independiente con Thymeleaf, Client Controller y Service Proxy. Ver [arquitectura y ejecución de P3](docs/P3-CAMBIOS.md), [validación del cliente](docs/validacion/Validar-P3.ps1). Acceso local del personal: http://127.0.0.1:8083/ .
>
> La documentación que sigue describe el estado de partida P2; sus registros de prueba son históricos y no se presentan como evidencia de P3.


**Sistema de gestión de contenedores y plantas de reciclaje**  
*Diseño de Software · Universidad de Deusto · Grupo 13*

Ecoembes es un servidor basado en **Java y Spring Boot** que proporciona una API REST para gestionar contenedores inteligentes, consultar sus lecturas de llenado y coordinar la asignación de residuos a plantas de reciclaje según la capacidad disponible.

El desarrollo se organiza en prototipos incrementales. El **Prototipo 1** establece el diseño del servidor, su API y la simulación de los sistemas externos. El **Prototipo 2** conserva esa base e incorpora persistencia de los datos de negocio y comunicaciones reales con dos servidores de planta independientes: PlasSB y ContSocket.

[**Arquitectura de P2 y decisiones de diseño**](docs/P2-CAMBIOS.md) · [**Diagramas UML**](#diseño-uml) · [**API REST**](docs/ARCHITECTURE.md#api-rest) · [**Ejecución local**](#ejecución-local)

> **Estado del Prototipo 2:** once operaciones REST en Ecoembes, dos operaciones REST en PlasSB y un protocolo TCP en ContSocket. La persistencia y las integraciones están incorporadas. La [memoria de P2](docs/entrega/Ecoembes%20-%20P2%20-%20Grupo%2013.pdf) y las evidencias de las ejecuciones se encuentran en `docs/`.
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
- **Integraciones extensibles:** los gateways son componentes de Spring con configuración propia; la factoría selecciona la instancia correspondiente al identificador de planta, sin exponer detalles de transporte a los servicios de aplicación.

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

El diagrama de clases y el diagrama de secuencia SD-05 corresponden al diseño de P2. Los diagramas SD-01 a SD-04 se conservan como referencia de P1. **Los SVG se pueden visualizar directamente en la [documentación de arquitectura](docs/ARCHITECTURE.md#diagramas-uml)**, además de descargarse individualmente.

| Diagrama | Visualización y archivos |
| --- | --- |
| **Diagrama de clases de P2** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagrama-de-clases) · [SVG](docs/diagramas/svg/Diagrama%20de%20Clases.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Clases.png) |
| **SD-01 · Sesión y contenedores** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2001%20-%20Sesi%C3%B3n%2C%20alta%20y%20consulta%20de%20contenedores.vpp) |
| **SD-02 · Capacidad y asignación** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2002%20-%20Capacidad%2C%20asignaci%C3%B3n%20y%20auditor%C3%ADa.vpp) |
| **SD-03 · Cierre de sesión** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2003%20-%20Logout%20e%20invalidaci%C3%B3n%20del%20token.vpp) |
| **SD-04 · Lectura de sensor** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#diagramas-de-secuencia) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.png) · [VPP](docs/visual-paradigm/Diagrama%20de%20Secuencia%2004%20-%20Registro%20de%20lectura%20del%20sensor.vpp) |
| **SD-05 · Consulta de la capacidad de las plantas (P2)** | [Ver en ARCHITECTURE.md](docs/ARCHITECTURE.md#sd-05--consulta-de-capacidad-p2) · [SVG](docs/diagramas/svg/Diagrama%20de%20Secuencia%2005%20-%20Consulta%20de%20la%20capacidad%20de%20las%20plantas%20de%20reciclaje.svg) · [PNG](docs/diagramas/png/Diagrama%20de%20Secuencia%2005%20-%20Consulta%20de%20la%20capacidad%20de%20las%20plantas%20de%20reciclaje.png) |

Los modelos de Visual Paradigm se conservan en [`docs/visual-paradigm/`](docs/visual-paradigm/). Los modelos y las exportaciones deben corresponder a la misma revisión de cada diagrama.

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

**Requisitos:** JDK 21 y conexión a Internet para la primera descarga de Gradle y de las dependencias. No es necesario instalar Gradle por separado. Comprobar `java -version` y `javac -version`; configurar `JAVA_HOME` si es necesario.

La raíz del repositorio contiene tres proyectos Gradle independientes: `ecoembes/`, `plassb/` y `contsocket/`. No se ejecuta Gradle desde la raíz, ya que cada proyecto dispone de su propio `build.gradle`, `settings.gradle` y Gradle Wrapper.

### Compilar y ejecutar las pruebas

Con los servidores detenidos, abrir PowerShell en la raíz del repositorio y ejecutar:

```powershell
foreach ($proyecto in @('ecoembes', 'plassb', 'contsocket')) {
    Push-Location $proyecto
    try {
        .\gradlew.bat clean build --no-daemon
        if ($LASTEXITCODE -ne 0) {
            throw "Error de compilacion o pruebas en $proyecto"
        }
    } finally {
        Pop-Location
    }
}
```

La tarea `build` incluye `test`. Si un proyecto no contiene pruebas, Gradle puede mostrar `test NO-SOURCE`. Los informes JUnit de cada proyecto que disponga de pruebas se generan en su propio directorio `build/reports/tests/test/index.html`; por ejemplo, `ecoembes/build/reports/tests/test/index.html`.

### Arrancar los tres servidores

Abrir **tres terminales independientes**, cada una inicialmente en la raíz del repositorio. Arrancar primero las dos plantas y después Ecoembes. Mantener las terminales abiertas durante las pruebas.

**Terminal 1 · ContSocket**

```powershell
cd contsocket
.\gradlew.bat run
```

**Terminal 2 · PlasSB**

```powershell
cd plassb
.\gradlew.bat bootRun
```

**Terminal 3 · Ecoembes**

```powershell
cd ecoembes
.\gradlew.bat bootRun
```

**Linux / macOS:** utilizar los mismos directorios y tareas, sustituyendo `.\gradlew.bat` por `./gradlew`. Si el archivo no tiene permiso de ejecución, aplicar `chmod +x gradlew` dentro del proyecto correspondiente.

| Servicio | Dirección |
| --- | --- |
| Ecoembes · HTTP | http://127.0.0.1:8080 |
| Ecoembes · Swagger UI | [Abrir Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) |
| Ecoembes · OpenAPI | http://127.0.0.1:8080/v3/api-docs |
| PlasSB · HTTP | http://127.0.0.1:8081 |
| PlasSB · Swagger UI | [Abrir Swagger UI](http://127.0.0.1:8081/swagger-ui/index.html) |
| PlasSB · OpenAPI | http://127.0.0.1:8081/v3/api-docs |
| ContSocket · TCP | `127.0.0.1:8082` |

La ruta `/` de los servidores HTTP puede devolver `404` porque no existe una página de inicio. ContSocket no ofrece HTTP ni Swagger: se prueba con un cliente TCP.

Para detener los servidores, pulsar `Ctrl+C` en cada terminal. Si es necesario detener un daemon de Gradle, ejecutar `.\gradlew.bat --stop` desde cualquiera de los proyectos.

### Importar en Eclipse

Con Eclipse y el soporte de Gradle (Buildship), utilizar **File > Import > Gradle > Existing Gradle Project** tres veces, seleccionando `ecoembes/`, `plassb/` y `contsocket/` respectivamente. Configurar JDK 21 y el Gradle Wrapper de cada proyecto. No importar la raíz como un único proyecto Gradle. Se recomienda utilizar los comandos de las terminales anteriores para arrancar los servidores con el directorio de trabajo correcto.

### Configuración y datos de demostración

Cada servidor tiene su propio archivo `src/main/resources/application.properties` dentro de su carpeta. Los puertos por defecto son 8080, 8081 y 8082. En Ecoembes, cada gateway recibe sus parámetros mediante `@Value`; la factoría recibe los componentes por constructor, selecciona el gateway y no conoce sus URLs ni sus puertos.

| Servidor | Archivo de configuración | Datos locales (desde la raíz del repositorio) |
| --- | --- | --- |
| Ecoembes | `ecoembes/src/main/resources/application.properties` | `ecoembes/data/ecoembes.mv.db` |
| PlasSB | `plassb/src/main/resources/application.properties` | `plassb/data/plassb.mv.db` |
| ContSocket | `contsocket/src/main/resources/application.properties` | Estado en memoria |

**Datos de demostración:** `ana.garcia@ecoembes.es` / `ana123` (cuenta ficticia local). La inicialización añade los ejemplos ausentes sin sobrescribir los datos existentes. Las bases se crean en la primera ejecución; reiniciar no equivale a restablecer las bases de datos. No es necesario incluir bases locales en el repositorio ni en la entrega.

## Pruebas y validación

Las pruebas JUnit de Ecoembes incluyen los casos de P1 adaptados a la persistencia, comprobaciones JPA, validación del orden de las operaciones de asignación y recuperación de notificaciones pendientes tras un fallo de comunicación. Para ejecutarlas, utilizar la compilación indicada en [Ejecución local](#ejecución-local) con los servidores detenidos.

Con los tres servidores arrancados y bases de demostración, abrir una **cuarta terminal** en la raíz del repositorio:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\docs\validacion\Validar-P2.ps1
```

El [script de P2](docs/validacion/Validar-P2.ps1) comprueba autenticación, lecturas, consultas, comunicación con las dos plantas, asignaciones e idempotencia. Crea un contenedor nuevo y una asignación en ContSocket; necesita al menos 0,00255 t de capacidad disponible en esa planta para la fecha de ejecución. La prueba directa de notificación de PlasSB no sustituye la comprobación de un aviso enviado desde Ecoembes. Si todas las comprobaciones del script son correctas, termina con `Comprobaciones correctas` y muestra el identificador de la asignación.

El script se distribuye con codificación UTF-8 con BOM para conservar los caracteres acentuados también en Windows PowerShell 5.1.

**Comprobaciones manuales complementarias:** contrastar el identificador de la asignación con la recepción en la consola de ContSocket; registrar desde Ecoembes otra asignación válida para PlasSB y comprobar su recepción; reiniciar Ecoembes y PlasSB sin borrar sus bases y comprobar que se conservan los datos registrados. Volver a iniciar sesión tras reiniciar Ecoembes. Las comprobaciones de reinicio no quedan demostradas únicamente por las pruebas JUnit con H2 en memoria.

La [batería HTTP de P1](docs/validacion/validar_api.mjs) se conserva como referencia histórica. Fue diseñada para el estado inicial en memoria de P1 y no debe considerarse una prueba de integración de P2 sin adaptación.

## Estructura del proyecto

```text
.
├── ecoembes/              # Servidor principal (Spring Boot)
│   ├── src/main/java/es/deusto/sd/ecoembes/
│   │   ├── facade/        # API REST
│   │   ├── service/       # Casos de uso y notificaciones
│   │   ├── dto/           # Datos de entrada y salida
│   │   ├── domain/        # Modelo de dominio
│   │   ├── dao/           # Acceso a datos con JPA
│   │   ├── state/         # Sesiones en memoria
│   │   ├── external/      # Factoría y gateways HTTP/TCP
│   │   └── exception/     # Errores y respuestas HTTP
│   ├── src/main/resources/application.properties
│   ├── src/test/          # Pruebas automatizadas
│   ├── gradle/wrapper/
│   ├── gradlew / gradlew.bat
│   ├── build.gradle
│   └── settings.gradle
├── plassb/                # Servidor REST, H2 y Gradle Wrapper propios
├── contsocket/            # Servidor TCP en memoria y Gradle Wrapper propio
├── docs/                  # Arquitectura, UML, validación y evidencias
│   ├── entrega/           # Memorias P1 y P2
│   ├── diagramas/         # SVG y PNG
│   ├── visual-paradigm/   # Modelos VPP
│   ├── evidencias/        # Capturas y resultados registrados
│   └── validacion/        # Scripts de pruebas
├── README.md
└── GIT.md
```

## Alcance del Prototipo 2

P2 incorpora la persistencia de los datos de negocio, los servidores externos y su integración real. La interfaz gráfica del personal y sus patrones de diseño se reservan para P3. Las sesiones de Ecoembes y el estado de ContSocket son deliberadamente volátiles. El prototipo se ejecuta en una instancia local de cada servidor; no pretende ofrecer garantías de concurrencia distribuida ni entrega exactamente una vez.

## Documentación y evidencias

**Prototipo 2**

- [Arquitectura, evolución y contratos de integración](docs/P2-CAMBIOS.md).
- [Script de validación de los tres servidores](docs/validacion/Validar-P2.ps1).
- [Memoria técnica del Prototipo 2 (PDF)](docs/entrega/Ecoembes%20-%20P2%20-%20Grupo%2013.pdf).
- [Diagrama de clases y diagrama SD-05](#diseño-uml).
- Evidencias de la ejecución de P2 del 03/12/2026: [Ecoembes (11 capturas)](docs/evidencias/ecoembes/), [PlasSB (2 capturas)](docs/evidencias/plassb/) y [ContSocket (2 capturas)](docs/evidencias/contsocket/). Estos registros son anteriores al ajuste final de la factoría; no acreditan por sí solos la compilación o integración de la revisión final.

**Prototipo 1 · Referencia histórica**

- [Memoria técnica del Prototipo 1 (PDF)](docs/entrega/Ecoembes%20-%20P1%20-%20Grupo%2013.pdf).
- [Arquitectura y diagramas UML](docs/ARCHITECTURE.md).
- [Índice de evidencias de Swagger UI](docs/evidencias/swagger/README.md) y [registro de ejecuciones](docs/evidencias/swagger/resultados_ui.json).
- [Resultados de los 72 escenarios HTTP](docs/evidencias/http/resultados.json) y [script de validación](docs/validacion/validar_api.mjs).
- [Resumen de JUnit](docs/evidencias/pruebas/resumen_junit.json) y [registro de compilación Gradle](docs/evidencias/pruebas/gradle_clean_build.txt).
- [Especificación OpenAPI exportada](docs/evidencias/http/openapi.json).

Los resultados históricos de P1 enlazados corresponden a ejecuciones registradas el **11/11/2026**; las capturas de Swagger ilustran respuestas obtenidas en esa fecha. Los ejemplos de fechas de las peticiones deben adaptarse al día de ejecución cuando exista una ventana temporal de diez días.

Los fragmentos nuevos o adaptados con ayuda de ChatGPT se identifican en el código. La reflexión sobre su uso se incluye en la [memoria técnica de P2](docs/entrega/Ecoembes%20-%20P2%20-%20Grupo%2013.pdf).
