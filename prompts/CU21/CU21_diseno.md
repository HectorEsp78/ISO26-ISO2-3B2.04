# CU21 · Diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Haz el diseño de CU21: interfaces del servicio (I[Nombre]Service) y DTO/records de comun, arquitectura en capas (presentación, lógica, servicio de red, servidor, DAO), y cómo cumple los principios SOLID (indica qué principio justifica cada decisión). Reutiliza las clases, helpers y patrones de CU12 y CU13 que ya están en develop; dime explícitamente qué reutilizo y qué es nuevo, y no crees nada que no necesite el caso de uso. Redáctalo como DEC-xxx con la numeración libre, estado pendiente de aprobación, y dime a quién avisar.

Contexto que se le dio al asistente:

- La ficha y los diagramas de análisis de CU21 (PR #200), y el diseño, el código y las decisiones DEC-129 a DEC-132 de CU11, que CU21 generaliza.
- Los patrones de CU12 y CU13 (protocolo, `Respuesta`, conexiones y catálogos) y los de CU16 (validación del periodo).
- Reglas de la profesora: reutilizar el código existente y no programar de más.

## Qué generó la IA

- `docs/diseno/CU21/CU21_Diseno.md`: capas, interfaces y datos de `comun`, qué se reutiliza, qué se modifica y qué es nuevo, SOLID, consultas, trazabilidad y 56 casos de prueba.
- `docs/diagramas/CU21/`: clases de diseño (con los elementos nuevos, modificados y reutilizados en colores), secuencia de diseño y mockup (`.puml` y `.png`).
- Propuestas DEC-133 a DEC-136 en `DECISIONS.md`, pendientes de aprobación.

## Qué he revisado yo

- Que cada elemento marcado como reutilizado existe en `develop` con esa firma y que los cambios en código de CU11 son solo de visibilidad o el filtro opcional del médico.
- Que no se crea nada que CU21 no necesite y que no hay tablas ni códigos de error nuevos.
- Que ninguna consulta pide datos de los pacientes.
- Que los casos de prueba cubren las reglas de negocio y los flujos alternativos de la ficha.
