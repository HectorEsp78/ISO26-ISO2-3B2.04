<!--
Título de la PR: tipo(ámbito): descripción
Ejemplo: feat(CU12-servidor): alta de paciente con validación de DNI
Destino: develop (feature/*, bugfix/*), main (release/*, hotfix/*)
-->

## Issue
Closes #

## Caso de uso
CU · RF · Iteración · Módulo
<!-- Ejemplo: CU12 · RF12 · It1 · servidor -->

## Tipo de cambio
- [ ] Funcionalidad de un caso de uso (`feature/CUxx-módulo`)
- [ ] Pruebas (`feature/pruebas-CUxx`)
- [ ] Corrección de un error (`bugfix/…`)
- [ ] Release (`release/X.Y.Z`)
- [ ] Parche urgente (`hotfix/X.Y.Z`)
- [ ] Documentación, build o CI

## Qué cambia
<!-- Resumen técnico de los cambios: clases, interfaces y contratos afectados -->

## Cómo se ha probado
<!-- Casos de prueba diseñados (clases de equivalencia, valores límite, conjetura de errores) y dónde está la tabla -->

| Clase probada | N.º de tests | Cobertura |
|---|---|---|
|  |  |  |

## Uso de IA
- [ ] Este cambio incluye código generado con Copilot
- [ ] Los prompts están guardados en `prompts/CUxx/`
- [ ] He revisado el código generado: sin dependencias sobrantes, sin decisiones de arquitectura no acordadas y los métodos hacen lo que dicen

## Definition of Done
- [ ] Cumple los criterios de aceptación de la issue
- [ ] `mvn verify` pasa en local y el check `build` está en verde
- [ ] Cobertura de al menos el 75 % en el módulo
- [ ] Sin defectos críticos abiertos
- [ ] Commits con Conventional Commits y referencia a la issue (#n)
- [ ] Versiones actualizadas si procede: +0.1.0 en los módulos tocados al cerrar la iteración, +0.1.0 en el padre en una release (DEC-098)
- [ ] Wiki y `DECISIONS.md` al día
- [ ] Horas reales apuntadas en la issue y en el Excel de imputaciones

## Notas para quien revisa
<!-- Qué mirar con más atención, dudas o decisiones pendientes -->
