# CU17 · Implementación del servidor y de comun

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> Ahora quiero hacer el caso de uso con sus requisitos, analisis, diseño e implementacion como los otros para el CU17, coge toda la informacion que necesites o preguntamela a mi, ya he creado los issues, solo tienes que darme la descripcion de cada uno y es el #236, #237 y 238 respectivamente

Contexto que se le dio al asistente:

- El patrón de CU04 (`opiniones`, `ValidadorOpinion`, `ProtocoloOpinion`, `OperacionesOpinion`) y la especificación y decisiones DEC-147 a DEC-152 de CU17.
- Reutilizar la tabla `tipo_prueba` sin cambiarla (la leen CU06, CU13 y CU14), `ManejadorPeticiones`, `FabricaConexiones` y `ScriptSql`, y no modificar el código de otros casos de uso.
- Java 21, Maven, H2 en modo MySQL para las pruebas, cobertura de ramas mínima del 75 %.

## Decisiones que tomé cuando la IA preguntó

- Que CU17 configura dos grupos de parámetros: los tipos de prueba con su protocolo y el horario general del centro. El resto de RF17 (antelaciones de avisos, plazos por prioridad y otras políticas de citación) queda fuera y anotado como cuestión abierta.
- Que CU17 solo guarda y sirve los datos, sin cambiar el código ni las pruebas de ningún otro caso de uso.

## Qué se generó

- `comun`: `TramoHorario`, `TramoSemanal`, `ValidadorTipoPrueba`, `ValidadorHorario`, `ProtocoloConfiguracion` y los códigos de error `TIPO_PRUEBA_DUPLICADO` y `HORARIO_SOLAPADO`.
- `servidor`: paquete `configuracion` (`IConfiguracionService`, `ConfiguracionService`, `ConfiguracionDAO` y `ConfiguracionException`), `OperacionesConfiguracion`, su registro en `Servidor` y la tabla `horario_centro` en `01_esquema.sql` con el horario inicial en `02_datos.sql`.
- Pruebas JUnit de los validadores, del protocolo, del servicio y del DAO (con H2), de las operaciones y de integración por sockets.

## Qué he revisado yo

Que `mvn clean verify` pasa en los tres módulos, que el servicio no modifica ninguna tabla de otros casos de uso y que el orden de validación (campos, tipo existente, nombre repetido) es el de las decisiones.
