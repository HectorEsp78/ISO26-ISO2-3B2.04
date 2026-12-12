# CU03 – Corrección de la no conformidad NC-CU03-01

- **Herramienta:** Claude (Anthropic), en el hilo de trabajo de Álvaro.
- **Fecha:** 10/12/2026.
- **Origen:** pruebas cruzadas de Alberto (DEC-052, #153), casos CP-CU03-65 y CP-CU03-66.

## Prompt

> Alberto ha detectado en las pruebas cruzadas del CU03 que `consultarHistorial` con un rango
> invertido (hasta < desde) responde PACIENTE_NO_ENCONTRADO o PACIENTE_DE_BAJA en vez de
> CAMPO_NO_VALIDO en «hasta». Según el flujo 6.1 de la especificación, el paso 4 valida DNI y
> fechas antes del paso 5, que comprueba el paciente. Corrígelo y quita los @Disabled.

## Qué se cambió

- `HistorialService.consultarHistorial`: ahora valida primero el DNI/NIE, después el rango de
  fechas y por último comprueba que el paciente existe y está activo (pasos 4 y 5 del flujo 6.1).
  Se valida antes el DNI que las fechas para que un DNI mal escrito siga dando error en `dni`.
- `HistorialServicePruebasCU03Test`: quitados los `@Disabled` de CP-CU03-65 y CP-CU03-66.

## Revisión

- `mvn verify` en `comun` y `servidor`: BUILD SUCCESS, 0 fallos y 0 omitidos.
- `consultarPrueba` no cambia: no recibe fechas.
