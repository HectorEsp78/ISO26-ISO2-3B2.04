# CU09 · Implementación del servidor (issue #41)

- **Herramienta:** Claude (asistente de IA), 01/12/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Vale, ya tengo aprobado el diseño: vamos con el servidor de CU09.

Contexto que se le dio al asistente:

- Implementar el servidor de CU09 Gestionar informes según DEC-068 a DEC-073 y los diagramas de `docs/diagramas/CU09/`.
- Reutilizar el patrón de CU12 y CU13 (`I…Service`, `…Service`, `…DAO`, `…Exception`, `Operaciones…` y montaje en `Servidor.crear`).
- Usar `IConsultaPruebas` y `DatosPrueba` de CU10 (DEC-075) en lugar de duplicar el acceso a pruebas.
- Java 21, Maven, JDBC puro, H2 en las pruebas (DEC-093), JUnit y cobertura de ramas mínima del 75 %.

## Qué hizo la IA

- Paquete `informes`: `IInformeService`, `InformeService`, `InformeDAO`, `InformeException`, `IAlmacenImagenes` con `AlmacenImagenesEnDisco` y `AlmacenImagenesEnMemoria`, `INotificador` con `NotificadorSimulado` e `ImagenConContenido`.
- `red/OperacionesInformes` (8 operaciones del protocolo), las tablas `informe` e `imagen` en `01_esquema.sql` y la configuración de la carpeta de imágenes.
- 44 tests JUnit con H2 en memoria.

## Qué he revisado yo

- `InformeService.pruebaDelMedico` (traducción de la excepción de CU10) e `InformeDAO.insertar` (duplicado por UNIQUE).
- Que no se toca código de otros casos de uso salvo el montaje en `Servidor.crear`.
- `mvn verify` en local con `BUILD SUCCESS` (comun 121, servidor 190 y cliente 209 tests).

## Revisión por otra persona y CI

- PR #81, revisada por Óscar; check build en verde.
