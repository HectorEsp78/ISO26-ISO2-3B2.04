# CU20 · Especificación, análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Bueno, vamos a hacer mi siguiente caso de uso, ¿no? Mira cómo está el proyecto.
>
> (Sobre el alcance) Lo que tú veas mejor.

Contexto: CU20 «Integrar sistemas hospitalarios» (RF20, It22). El plan pide un punto de integración genérico con un
adaptador desacoplado y pruebas contra un sistema externo simulado. Se eligió el alcance «gestionar integraciones»:
alta, modificación, activación y prueba de conexión de los sistemas externos (HCE, admisión y RIS/PACS), sin
intercambio real de datos ni cambios en el código de otros casos de uso. Mismo estilo que CU17 y CU11.

## Qué se generó

- `docs/casos-de-uso/CU20/`: ficha ampliada (docx y pdf) con flujos 6.1 a 6.5, FA-01 a FA-08, RN-01 a RN-07 y CA-01 a CA-10.
- `docs/diagramas/CU20/`: clases y secuencia de análisis (BCE, DEC-094), clases y secuencia de diseño y mockup, en PlantUML con su PNG.
- `docs/diseno/CU20/CU20_Diseno.md`: capas, patrón Adaptador, tabla, trazabilidad y casos de prueba CP-CU20-01 a 78.
- `DECISIONS.md`: DEC-153 a DEC-158, pendientes de aprobación.

## Qué he revisado yo

- Que el alcance coincide con lo que dice el plan para la It22 y que lo que queda fuera está anotado (DEC-153).
- Que los diagramas coinciden con el código de las PR del servidor y del cliente.
- Que las decisiones no cambian nada de otros casos de uso.
