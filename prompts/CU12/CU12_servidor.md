# CU12 · Implementación del servidor (issue #27)

- **Herramienta:** Claude Code (asistente de IA), 26/11/2026.
- **Responsable:** Héctor Espinosa Navarro.
- **PR:** #75 (`feature/CU12-servidor`; sustituye a la #72, que se cerró porque aún no tenía los tests).

## Prompt

> ahora quiero que desarrolles e implementes el CU12 en la parte del servidor. pregúntame todo lo que necesites antes. 

Respuestas que di a las preguntas del asistente:

- Rama de partida, porque el servidor necesita el módulo `comun` de la PR #50: «acabo de mergear esa rama, ya puedes crear la nueva rama feature/CU12-servidor»
- Pruebas de la base de datos: H2 en memoria (DEC-093).
- Enlace con CU13 (DEC-048 y DEC-063): interfaz `IPacienteService` y un gancho para cancelar las citas (`CancelacionCitas`).
- Script SQL y credenciales de desarrollo: dentro del módulo `servidor`.

Peticiones posteriores en la misma sesión:

> ahora dime cómo puede usar el CU13 lo que necesita de mi cu

## Qué se generó

- `servidor/pom.xml`: MySQL Connector/J, H2 para las pruebas y arranque con `exec-maven-plugin`.
- `pacientes`: `IPacienteService`, `PacienteService`, `PacienteDAO`, `PacienteException` y `CancelacionCitas`.
- `persistencia`: `FabricaConexiones`, `ScriptSql`, `ErrorPersistencia` y el esquema `sql/01_esquema.sql`.
- `red`: `ServidorSockets`, `ManejadorPeticiones` y `OperacionesPacientes` (protocolo de la DEC-057).
- `Configuracion`, `Servidor` y `Principal`.
- Las decisiones DEC-091 a DEC-093 en `DECISIONS.md` y las referencias del código renumeradas.

## Qué he revisado yo

- Que el código no tiene dependencias sobrantes ni decisiones de arquitectura que no hubiéramos acordado.
- Que los métodos hacen lo que dicen.
- Que el servidor arranca contra MySQL y el cliente trabaja con él por sockets.
