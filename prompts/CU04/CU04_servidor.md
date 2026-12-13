# CU04 · Implementación del servidor y de comun

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> quiero que hagas lo mismo de requisitos, analisis diseño e implemnetacion, no las pruebas cruzadas del CU04, sino que es el que me toca a mi hacer todo menos las pruebas cruzadas

Contexto que se le dio al asistente:

- El patrón de CU03 (`historial`, `ValidadorHistorial`, `ProtocoloHistorial`, `OperacionesHistorial`) y la especificación y decisiones DEC-137 a DEC-142 de CU04.
- Reutilizar `ValidadorPaciente`, `ComprobacionPaciente` (CU12), `ManejadorPeticiones`, `FabricaConexiones` y `ScriptSql`, y leer las tablas `prueba`, `solicitud` y `tipo_prueba` sin cambiarlas.
- Java 21, Maven, H2 en modo MySQL para las pruebas, cobertura de ramas mínima del 75 %.

## Qué se generó

- `comun`: `CategoriaIncidencia`, `IncidenciaPaciente`, `EncuestaSatisfaccion`, `PruebaValorable`, `ValidadorOpinion`, `ProtocoloOpinion` y el código de error `ENCUESTA_YA_EXISTE`.
- `servidor`: paquete `opiniones` (`IOpinionService`, `OpinionService`, `OpinionDAO`, `OpinionException`), `OperacionesOpinion`, su registro en `Servidor` y las tablas `incidencia_paciente` y `encuesta_satisfaccion` en `01_esquema.sql`.
- Pruebas JUnit del validador, del protocolo, del servicio (con H2), de las operaciones y de integración por sockets.

## Qué he revisado yo

Que `mvn clean verify` pasa en los tres módulos, que el servicio no modifica ninguna tabla de otros casos de uso y que el orden de validación (campos, paciente, prueba, encuesta repetida) es el de las decisiones.
