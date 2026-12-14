# CU23 · Diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Haz el diseño de CU23: interfaces del servicio (I[Nombre]Service) y DTO/records de comun, arquitectura en capas (presentación, lógica, servicio de red, servidor, DAO), y cómo cumple los principios SOLID (indica qué principio justifica cada decisión). Reutiliza las clases, helpers y patrones de CU12 y CU13 que ya están en develop; dime explícitamente qué reutilizo y qué es nuevo, y no crees nada que no necesite el caso de uso. Redáctalo como DEC-xxx con la numeración libre, estado pendiente de aprobación, y dime a quién avisar.

Contexto que se le dio al asistente:

- El análisis de CU23 (`docs/diagramas/CU23/`) y las decisiones DEC-039, DEC-057, DEC-059, DEC-072, DEC-091, DEC-092, DEC-093, DEC-099, DEC-111 y DEC-136.
- El código de CU12 (`pacientes`, `OperacionesPacientes`, `ServicioPacientes*`, `GestorPacientesCliente`) y de CU13 (`CitaService`, `ComprobacionPaciente`), y `ManejadorPeticiones`, `Servidor.crear` y `AplicacionCliente` de `develop`.
- Las issues #252, #254 y #255.

## Qué generó la IA

- `docs/diseno/CU23/CU23_Diseno.md`: capas, interfaces y datos, qué se reutiliza y qué es nuevo, SOLID, qué hay que acordar y qué queda fuera.
- `docs/diagramas/CU23/`: clases y secuencia de diseño (`.puml`).
- DEC-160 a DEC-163 en `DECISIONS.md`, pendientes de aprobación.

## Qué he revisado yo

- Que el valor de los intentos (5), el bloqueo (15 min), las iteraciones de PBKDF2 y los límites de los campos son una propuesta, no un dato de la especificación.
- Que el sobre `SESION;token;…` no cambia ninguna operación existente y que el cambio en los 16 servicios por sockets es de una línea.
- Que `Usuario`, `Rol` y la creación de la contraseña de un usuario nuevo se acuerdan con CU18.
- Que la contraseña viaja en claro por el protocolo de texto (DEC-039) y que se dice en la memoria.
