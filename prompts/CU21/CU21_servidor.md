# CU21 · Servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Implementa el servidor de CU21 en feature/CU21-servidor desde develop según las DEC aprobadas. Reutiliza lo existente (ManejadorPeticiones, ScriptSql, FabricaConexiones, helpers de Operaciones…) y extrae lo duplicado a una clase común solo si no toca código de otro compañero sin avisar. Dame un parche aplicable con git apply, la sección SQL, y los pasos exactos: rama, aplicar, mvn verify, commits con (#n), push y PR con Closes #[sub-issue] y Refs #[issue padre]. Escribe los tests de CU21 a partir de la tabla de casos: cada test lleva el identificador de su caso en @DisplayName.

Contexto que se le dio al asistente:

- El diseño de CU21 (`docs/diseno/CU21/CU21_Diseno.md`, con 56 casos de prueba) y las propuestas DEC-133 a DEC-136, todavía pendientes de aprobación.
- El código de CU11 (estadísticas del médico), que CU21 generaliza, y los patrones de CU13 (catálogos) y CU16 (validación del periodo).
- Reglas de la profesora: reutilizar el código existente y no programar de más.

## Qué generó la IA

- `comun`: `LineaUsoMedico` y `ProtocoloEstadisticasGlobales`.
- `servidor`: paquete `estadisticasglobales` (`IEstadisticasGlobalesService`, `EstadisticasGlobalesService`, `IUsoMedicosDAO`, `UsoMedicosDAO`), `OperacionesEstadisticasGlobales` y su registro en `Servidor`.
- Cambios mínimos en CU11: médico opcional en `EstadisticasDAO` e `IEstadisticasDAO`, y visibilidad de paquete en `OperacionesEstadisticas` y `ProtocoloEstadisticas`.
- 36 tests (CP-CU21-01 a 36), cada uno con su identificador en `@DisplayName`.

## Qué he revisado yo

- Que el médico nulo en `EstadisticasDAO` no cambia el comportamiento de CU11 (CP-CU21-22) y que el resto de tests de CU11 sigue en verde.
- Que ninguna consulta pide datos de los pacientes (CP-CU21-36) y que todas son de solo lectura (CP-CU21-27).
- Que no hay tablas ni códigos de error nuevos y que no se ha creado nada que CU21 no necesite.
- Que `mvn verify` pasa en local (BUILD SUCCESS en los tres módulos) con cobertura de ramas del 100 % en el código nuevo.