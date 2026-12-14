# CU16 · Pruebas cruzadas de informes operativos (issue #177)

- **Herramienta:** asistente de IA con la skill común `Skills/pruebas-cu` (DEC-096), 13/12/2026.
- **Responsable de las pruebas:** integrante distinto del autor de CU16 (DEC-052). Implementación de CU16: Héctor Espinosa Navarro.
- **Rama:** `feature/pruebas-CU16` · **PR:** #230.

## Prompt

> Haz las pruebas cruzadas del CU16 con la skill `pruebas-cu`: primero los pasos 1 y 2 para que los apruebe, y después los tests, `mvn verify`, `mvn surefire-report:report-only` y el informe para la wiki.
>
> No modifiques el código de producción ni los tests del autor. Los nuevos casos deben empezar después del último `CP-CU16` usado y llevar su identificador en `@DisplayName`.
>
> Si un test falla contra un supuesto, no cambies el valor esperado para que pase: para y enséñame el caso.

Contexto que se le dio al asistente:

- La skill `pruebas-cu` (4 pasos: valores de prueba, Each Use, tests JUnit 6 tras aprobación humana e informes Surefire + JaCoCo).
- La especificación `docs/casos-de-uso/CU16/CU16_Generar_informes_operativos.docx`, el diseño `docs/diseno/CU16/CU16_Diseno.md`, el mockup `docs/diagramas/CU16/CU16_Mockup.puml` y `DECISIONS.md` (`DEC-125` a `DEC-128`, `DEC-043`, `DEC-046`, `DEC-052`, `DEC-060`, `DEC-118`).
- El código y las 15 clases de test ya existentes de CU16 (`CP-CU16-01` a `CP-CU16-88`).
- Sin dependencias nuevas (Java puro + JUnit 6 + H2 en memoria) y cobertura de ramas mínima del 75 % (`DEC-033`, `DEC-060`).

## Qué hizo la IA

- Revisó los 88 identificadores existentes y diseñó 47 casos nuevos, `CP-CU16-89` a `CP-CU16-135`, con CE, AVL y Each Use aislando cada clase inválida.
- Implementó 12 clases nuevas `*PruebasCU16Test` en `comun`, `servidor` y `cliente`, reutilizando `BaseDatosInformesOperativos` y `ServidorSimuladoInformes` sin modificarlos.
- No modificó código de producción ni tests del autor.
- Ejecutó `mvn verify` (`EXIT=0`) y `mvn surefire-report:report-only` (`EXIT=0`).

## Correcciones de casos acordadas

- `CP-CU16-97`: dos iteraciones con el mismo ID; `(disponibles=0, ocupados=0)` → sin porcentaje y `(120, 0)` → `0,0`.
- `CP-CU16-99`: se elimina el estado imposible `total=0` con motivos.
- `CP-CU16-101`: citas consecutivas en vez de solapadas (`DEC-043`).
- `CP-CU16-103`: franjas no solapadas (`DEC-118`).
- `CP-CU16-106`: `10/12 → 20/12` son 10 días; no se limita a 0.
- `CP-CU16-117`: solo se comprueba que el DAO devuelve la fila.
- `CP-CU16-118`: citas `PROGRAMADA` con motivo nulo/vacío (`DEC-046`).
- `CP-CU16-123`: se descarta la fecha con espacios no documentada.

## Supuestos pendientes de validación

- `CP-CU16-105`: orden `URGENTE → PREFERENTE → ORDINARIO`, no fijado en la documentación.
- `CP-CU16-113`: catálogo vacío → listas vacías, caso defensivo no documentado.

## Verificación

- Surefire: 159 tests de CU16 (93 del autor + 66 nuevos), 0 fallos, 0 errores, 0 omitidos.
- JaCoCo (ramas): `comun` 83,8 %, `servidor` 83,3 %, `cliente` 89,4 %.
- Check `build` de GitHub Actions: en verde.

## Qué he revisado yo

- Que no se solapan IDs con los tests del autor.
- Que cada valor inválido se prueba por separado.
- Que las correcciones de casos están documentadas como tales y no como defectos de producción.
- Que las métricas del informe coinciden con Surefire y JaCoCo.

## Revisión por otra persona y CI

- PR #230 abierta contra `develop`, pendiente de aprobación y merge en el turno de CU16 dentro del orden de cierre (`DEC-095`).
