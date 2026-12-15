# CU24 · Corrección del puerto de mysqldump (DEF-CU24-01)

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Héctor Espinosa Navarro.

## Prompt

> si hace falta crea una rama bugfix/... para arreglar errores

Contexto: en la prueba de restauración, con `localhost` y un puerto distinto del 3306, la copia salió de otro MySQL.

## Qué se generó

- `protocol=TCP` en el fichero temporal de credenciales de `VolcadorMysqldump`, con su test (`CP-CU24-18`) y el diseño
  actualizados.
