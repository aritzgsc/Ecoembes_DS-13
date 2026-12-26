# Revisión de regresión de P1 después de P3

El contrato REST que se construyó en P1 se mantiene en P2 y P3. La revisión de P1 recibió 88/100 y el comentario general «Buen trabajo, algún ajuste menor». No se detalló una corrección concreta, por lo que se comprueba la funcionalidad existente en vez de revertir la persistencia introducida después.

## Operaciones conservadas

| Método | Ruta bajo /api | Uso en el cliente |
|---|---|---|
| POST | /auth/login | Iniciar sesión |
| POST | /auth/logout | Cerrar sesión |
| GET | /containers | Listado |
| POST | /containers | Alta |
| GET | /containers/{containerId}/readings | Histórico |
| POST | /containers/{containerId}/readings | Sensor simulado desde Swagger, sin token |
| GET | /zones/{postalCode}/containers | Uso/estado por zona y fecha |
| GET | /plants | Lista de plantas |
| GET | /plants/{plantId}/capacity | Capacidad diaria |
| GET | /plants/{plantId}/assignments | Asignaciones registradas |
| POST | /plants/{plantId}/assignments | Asignación múltiple |

EcoembesFacade sigue delegando en AppService y convierte el resultado mediante DtoAssembler. ServerState mantiene la sesión del servidor; HttpSession, en el proyecto cliente, solo conserva el token obtenido. La aplicación no comparte la BBDD ni las entidades del servidor.

## Validación de regresión

La ejecución de las 71 pruebas existentes se realizó durante la revisión de P2/P1 y todas fueron correctas, sin fallos ni omisiones, usando el POM temporal con dependencias equivalentes a las declaradas en Gradle. Destacan 13 pruebas de EcoembesFacade, 5 de EcoembesFacadeHttp (incluida la cobertura de las once operaciones y sus códigos HTTP), 5 de GlobalExceptionHandler y 4 de DtoAssembler. También se verifican autenticación, concurrencia, contenedores, reglas de asignación y persistencia.

En los 12 tests nuevos del cliente se comprobó que la coordinación usa la interfaz y que los datos y estados del servidor se interpretan. Esto no sustituye al ensayo con los cuatro procesos en ejecución. La evidencia histórica de Swagger de P1 sigue archivada y no se presenta como captura actual.

Script adicional: Validar-Contrato-P1.ps1 lee el OpenAPI actual del servidor, verifica las once combinaciones HTTP/ruta y conserva el resto de funciones de P1. Para repetir pruebas de comportamiento, usar las pruebas del servidor y Validar-P2.ps1 sobre la versión actual. No es adecuado volver a lanzar el script histórico de P1, que esperaba el estado simulado anterior a P2.

## Límites

La compilación de Gradle en el portátil debe hacerse con JDK 21 instalado. La base, la configuración, las operaciones y los tres proyectos del servidor original no se modificaron durante P3. No se añadieron funcionalidades de otros temas al proyecto por gusto.
