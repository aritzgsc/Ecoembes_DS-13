# Arquitectura de Ecoembes · Prototipo 2

[← Volver al README](../README.md) · [Arquitectura de P1](ARCHITECTURE.md)

Este documento presenta la evolución del servidor Ecoembes desde el **Prototipo 1** hasta el **Prototipo 2**, con especial atención a la persistencia, las comunicaciones entre servidores y las decisiones de diseño que permiten conservar los casos de uso originales.

El punto de partida es la revisión de P1 identificada por el commit [`f630e7a`](https://github.com/aritzgsc/Ecoembes_DS-13/commit/f630e7a2c379e2f00103d4fd61d2229dd46b3582). Se mantienen las convenciones del proyecto: clases y operaciones en inglés, documentación y mensajes funcionales en español.

## Visión general

P2 conserva los tres tipos de participantes de P1: personal de Ecoembes, sensores y plantas de reciclaje. La diferencia es que los servidores de planta ya no se simulan dentro de Ecoembes: cada uno se ejecuta de forma independiente y ofrece su propio contrato de comunicación.

| Aspecto | Prototipo 1 | Prototipo 2 |
| --- | --- | --- |
| API de Ecoembes | Once operaciones REST. | Se conservan las once operaciones. |
| Datos de negocio | Colecciones en memoria. | Entidades JPA y base H2 en disco. |
| Sesiones | Tokens en memoria. | Se mantiene el mismo comportamiento. |
| PlasSB | Gateway simulado. | Servidor REST con H2. |
| ContSocket | Gateway simulado. | Servidor TCP con estado en memoria. |
| Selección de integración | Adaptadores internos. | Factoría y contrato común de gateways. |
| Notificaciones | Simuladas. | Aviso real posterior al registro, con reintento. |
| Validación | JUnit y escenarios HTTP de P1. | Pruebas adaptadas a JPA y validación HTTP/TCP. |

## Organización del código

### Servidor Ecoembes

Los tres servidores son proyectos Gradle independientes en `ecoembes/`, `plassb/` y `contsocket/`, cada uno con su propio Gradle Wrapper. Las instrucciones de compilación, arranque e importación en Eclipse están en el [README](../README.md#ejecución-local).

El servidor Ecoembes conserva su estructura por responsabilidades. Se incorpora el paquete `dao` y se amplían los servicios de aplicación y las integraciones.

| Paquete | Responsabilidad | Componentes del diseño |
| --- | --- | --- |
| `facade` | Exponer los casos de uso mediante HTTP. | `EcoembesFacade` |
| `service` | Aplicar reglas y coordinar persistencia y comunicación. | `AuthAppService`, `ContainerAppService`, `PlantAppService`, `AssignmentAppService`, `AssignmentNotificationService` |
| `dto` | Separar las representaciones REST del modelo de dominio. | DTOs y `DtoAssembler` |
| `domain` | Representar los conceptos de negocio y sus relaciones. | `Employee`, `Container`, `ContainerReading`, `RecyclingPlant`, `PlantCapacityRecord`, `Assignment`, `FillLevel` |
| `dao` | Consultar y almacenar entidades persistentes. | `EmployeeDAO`, `ContainerDAO`, `RecyclingPlantDAO`, `PlantCapacityDAO`, `AssignmentDAO` |
| `state` | Gestionar las sesiones activas. | `ServerState` |
| `external` | Seleccionar y encapsular los protocolos de planta. | `RecyclingPlantGatewayFactory`, `RecyclingPlantGateway`, `PlasSBGateway`, `ContSocketGateway`, `PlantAssignmentNotice` |
| `exception` | Traducir errores de aplicación en respuestas HTTP. | `GlobalExceptionHandler`, `PlantCommunicationException` y excepciones funcionales de P1 |

`DataInitializer` incorpora los datos de demostración que aún no existen en la base de datos. Se mantiene la inyección de dependencias por constructor.

### Servidores de planta

| Servidor | Organización |
| --- | --- |
| PlasSB | `PlasSBFacade` recibe peticiones REST; `PlasSBPlantService` aplica las reglas; `CapacityDayDAO` y `ReceivedAssignmentDAO` gestionan `CapacityDay` y `ReceivedAssignment`. |
| ContSocket | `ContSocketServer` escucha conexiones; `PlantSocketHandler` interpreta mensajes; `ContSocketPlantService` mantiene capacidades y avisos en memoria. |

## Persistencia

Ecoembes y PlasSB utilizan bases H2 independientes. No comparten tablas ni acceden directamente a la base del otro servidor.

| Información | Representación | Comportamiento al reiniciar |
| --- | --- | --- |
| Empleados | `Employee` | Se conservan, incluidos los hashes BCrypt. |
| Sesiones | `ServerState` | Se pierden; es necesario volver a iniciar sesión. |
| Contenedores | `Container` | Se conservan los datos registrados. |
| Lecturas | `ContainerReading`, embebida en el modelo persistente del contenedor | Se conserva el historial diario. |
| Plantas | `RecyclingPlant` | Se conservan las plantas registradas. |
| Histórico de capacidad | `PlantCapacityRecord` | Se conserva la última capacidad declarada por planta y fecha. |
| Asignaciones | `Assignment` | Se conservan identificador, contenedores, cantidades, empleado, fecha de registro y estado de notificación. |
| Datos de PlasSB | `CapacityDay`, `ReceivedAssignment` | Se conservan las capacidades y los avisos recibidos. |
| Datos de ContSocket | Colecciones de `ContSocketPlantService` | Se pierden; la capacidad se vuelve a calcular a partir de la fecha. |

Las bases se crean con `spring.jpa.hibernate.ddl-auto=update`. La inicialización no sustituye los datos existentes: en una base vacía carga tres empleados, diez contenedores con lecturas de ejemplo y dos plantas. Las lecturas de ejemplo no se regeneran diariamente al reiniciar.

## Flujos funcionales

### Autenticación y lecturas

El inicio de sesión consulta `EmployeeDAO`, comprueba la contraseña mediante BCrypt y genera un token que se almacena en `ServerState`. El token no tiene caducidad automática. El cierre de sesión y el reinicio del proceso lo invalidan.

El alta de un contenedor no crea una lectura ficticia. El sensor transmite la cantidad de envases; Ecoembes determina la fecha y calcula el nivel de llenado según la proporción respecto a la capacidad:

| Nivel | Proporción |
| --- | --- |
| `GREEN` | Menos del 50 %. |
| `ORANGE` | Desde el 50 % hasta menos del 85 %. |
| `RED` | Desde el 85 %. |

Se admite una lectura por contenedor y día. El histórico público conserva el formato de P1: fecha y cantidad de envases, sin exponer el nivel de llenado en esa respuesta.

### Consulta de capacidad de las plantas

La consulta se limita a diez días: hoy y los nueve siguientes. El servicio comprueba la planta y la fecha, solicita la capacidad al gateway correspondiente y guarda o actualiza el registro de esa planta y fecha solo tras una respuesta externa correcta.

El diagrama de secuencia detallado de esta consulta está disponible en [SVG](diagramas/svg/Diagrama%20de%20Secuencia%2005%20-%20Consulta%20de%20la%20capacidad%20de%20las%20plantas%20de%20reciclaje.svg) y [PNG](diagramas/png/Diagrama%20de%20Secuencia%2005%20-%20Consulta%20de%20la%20capacidad%20de%20las%20plantas%20de%20reciclaje.png), y se incluye en la [memoria de P2](entrega/Ecoembes%20-%20P2%20-%20Grupo%2013.pdf). Las plantas externas se representan como cajas negras; se detalla la interacción dentro de Ecoembes.

La capacidad disponible se calcula restando las toneladas ya asignadas para esa planta y fecha a la capacidad total declarada. Una capacidad total de cero es un resultado válido; una planta inaccesible produce un error de comunicación `502`, no una capacidad ficticia de cero. El histórico conserva registros anteriores, aunque sus fechas dejen de pertenecer a la ventana de consulta.

### Asignaciones y auditoría

La asignación se procesa como una operación completa. Antes de consultar la planta externa, se comprueba primero que la fecha esté presente, después la existencia de la planta, la ventana temporal, la selección de identificadores, la existencia de los contenedores, los duplicados para esa fecha y la disponibilidad de lecturas. Solo entonces se consulta la capacidad y se comprueba que la carga estimada cabe en la planta.

Se mantiene la equivalencia del prototipo de **0,03 kg por envase**. Un contenedor no puede asignarse dos veces para la misma fecha, ni siquiera a plantas diferentes. Si la operación es aceptada, se guarda una asignación con el empleado responsable y los totales calculados.

### Notificaciones y recuperación de errores

La respuesta `201 Created` confirma el registro local de la asignación, no la recepción remota del aviso. `AssignmentNotificationService` consulta periódicamente las asignaciones pendientes y envía a la planta su identificador, fecha, número de contenedores y cantidad de envases.

El intervalo configurado es de 5000 ms entre ejecuciones del servicio. PlasSB conserva los avisos en H2 y ContSocket los conserva durante la vida de su proceso. Ambos aceptan una repetición idéntica de un aviso y rechazan el mismo identificador con datos distintos. No se garantiza entrega exactamente una vez ni recuperación del estado interno perdido al reiniciar ContSocket.

## Contratos de comunicación

La API pública de Ecoembes conserva las once operaciones descritas en la [API REST de P1](ARCHITECTURE.md#api-rest). El error `502 Bad Gateway` se añade para distinguir los fallos de comunicación de los errores funcionales `400`, `401`, `404` y `409`.

### PlasSB · HTTP/JSON

Dirección por defecto: `http://127.0.0.1:8081`. La API se puede explorar desde [Swagger UI](http://localhost:8081/swagger-ui/index.html).

| Método | Endpoint | Respuestas previstas |
| --- | --- | --- |
| `GET` | `/api/capacity/{date}` | `200` capacidad total; `400` fecha incorrecta. |
| `POST` | `/api/assignments` | `204` aviso registrado o idéntico; `400` aviso inválido; `409` identificador con datos distintos. |

Ejemplo de capacidad (fecha ilustrativa, sustituir por una de la ventana vigente):

```json
{
  "date": "2026-12-03",
  "totalTons": 0.4
}
```

Ejemplo de notificación:

```json
{
  "assignmentId": 123,
  "date": "2026-12-03",
  "containerCount": 2,
  "packageCount": 850
}
```

### ContSocket · TCP

Dirección por defecto: `127.0.0.1:8082`. El protocolo usa texto UTF-8, campos separados por `|` y un mensaje terminado en salto de línea por conexión.

| Operación | Petición | Respuesta correcta |
| --- | --- | --- |
| Capacidad | `CAPACITY\|2026-12-03` | `OK\|2026-12-03\|0.3` |
| Notificación | `ASSIGNMENT\|123\|2026-12-03\|2\|850` | `OK\|123` |

Los valores de capacidad son ilustrativos; el perfil real depende de la fecha. `ERROR|BAD_REQUEST` indica formato o datos incorrectos; `ERROR|CONFLICT` indica que existe un aviso con ese identificador y otro contenido.

### Configuración

Las propiedades de comunicación de Ecoembes se encuentran en `ecoembes/src/main/resources/application.properties`. PlasSB y ContSocket tienen sus propios archivos de configuración en los directorios `src/main/resources/` de sus respectivos proyectos.

| Propiedad de Ecoembes | Valor por defecto |
| --- | --- |
| `ecoembes.plants.plassb.base-url` | `http://127.0.0.1:8081` |
| `ecoembes.plants.contsocket.host` | `127.0.0.1` |
| `ecoembes.plants.contsocket.port` | `8082` |
| `ecoembes.plants.timeout-ms` | `2000` |
| `ecoembes.notifications.retry-delay-ms` | `5000` |

## Decisiones de diseño y límites

- **DAO y JPA:** separan el acceso a datos de los casos de uso y permiten conservar el estado sin introducir SQL en los servicios de aplicación.
- **Gateway y Factory:** `PlasSBGateway` y `ContSocketGateway` son componentes de Spring registrados con los nombres `PLASSB` y `CONTSOCKET`. Cada uno recibe por constructor, mediante `@Value`, las propiedades que necesita. `RecyclingPlantGatewayFactory` recibe por constructor un `Map<String, RecyclingPlantGateway>` con las implementaciones y conserva una copia no modificable. `getGateway(plantId)` selecciona la instancia existente o lanza `NotFoundException` si el identificador no está registrado. Spring crea los componentes; la factoría no crea nuevas instancias durante la consulta ni necesita conocer sus direcciones o puertos. Los servicios de aplicación dependen únicamente del contrato común y de la factoría, no del protocolo concreto.
- **Concurrencia:** `AssignmentAppService` serializa el registro de asignaciones dentro de una instancia de Ecoembes. La persistencia protege la unicidad de las lecturas y del histórico por planta y fecha. No se ofrece la misma garantía con varias réplicas concurrentes.
- **Perfiles de capacidad:** dependen de la fecha del calendario. La capacidad total no disminuye en las plantas por recibir un aviso; Ecoembes calcula las toneladas disponibles a partir de sus asignaciones.
- **Alcance:** no se desarrolla todavía la interfaz gráfica de negocio de P3 ni la planificación operativa de rutas y camiones. Swagger se utiliza para explorar y probar las API REST.

## Pruebas y evidencias

| Modalidad | Objetivo | Recurso |
| --- | --- | --- |
| JUnit | Regresión de P1, reglas funcionales, orden de validación y persistencia JPA. | `ecoembes/src/test/` |
| Validación funcional | Recorrer los casos de uso mediante HTTP y comprobar ambos protocolos. | [Validar-P2.ps1](validacion/Validar-P2.ps1) |
| Comprobaciones manuales | Reiniciar servidores, contrastar registros H2, simular caídas y comprobar notificaciones. | Procedimiento de ejecución del [README](../README.md#ejecución-local). |
| Swagger UI | Explorar las once operaciones de Ecoembes y las dos de PlasSB. | [Ecoembes](http://localhost:8080/swagger-ui/index.html) · [PlasSB](http://localhost:8081/swagger-ui/index.html) |

Las pruebas de persistencia de Ecoembes utilizan una base H2 de prueba independiente. El script de integración utiliza los tres procesos locales ya iniciados y modifica sus datos de demostración. Las comprobaciones de reinicio y caída de los servidores se realizan de forma manual como complemento de las pruebas automatizadas. Las pruebas JUnit incluyen la recuperación de una notificación pendiente tras un fallo de comunicación. La [memoria de P2](entrega/Ecoembes%20-%20P2%20-%20Grupo%2013.pdf) recoge las evidencias de las operaciones y la reflexión sobre el uso de IA. Las 15 capturas de la ejecución del 03/12/2026 se conservan por servidor: [Ecoembes](evidencias/ecoembes/) · [PlasSB](evidencias/plassb/) · [ContSocket](evidencias/contsocket/). Corresponden a una ejecución anterior al ajuste final de la factoría; los resultados históricos de P1 tampoco se presentan como resultados de P2.

---

[← Volver al README](../README.md)
