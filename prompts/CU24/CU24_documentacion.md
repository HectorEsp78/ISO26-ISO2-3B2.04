# CU24 · Especificación, diseño y decisiones (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Héctor Espinosa Navarro.

## Prompts

> Vamos a pasar al desarrollo de del cuarto bloque, el cuarto y último bloque. A mí me toca hacer el caso de uso 24. Así que nada, voy a crear las issues y tú quiero que me des la plantilla rellenada de esas issues, ¿de acuerdo?

> Ya están creadas, empieza con la ficha de Requisitos

> una vez terminada la fase de Requisitos. Quiero que prosigas tú solo con la fase de análisis, luego la de diseño y te quedes ahí una vez terminada la de diseño, ¿vale? Para ver yo todo lo que has hecho y al final me des todos los comandos para subirlo todo, ¿vale? Quiero que generes las correspondientes ramas necesarias con la nomenclatura que llevamos de costumbre. Y al final me des los comandos para subir todo de una forma estructurada. Quiero que sigas el mismo procedimiento que hemos llevado hasta el momento con los otros casos de uso y ya está.

Contexto que se le dio al asistente:

- Fuentes del repositorio: el enunciado de RF24 (`Especificacion_de_Requisitos.pdf`), la ficha de CU24 en `Casos_de_Uso.pdf` (administrador, prioridad Baja, It24), la `Nueva_Planificacion_PUD.pdf` (20 h, R2 · A4 · D7 · I4 · P3; «D es la parte principal: dónde y con qué nombre se guarda la copia, cómo se lanza desde el cliente y cómo garantizar que sea consistente sin parar el servidor») y el requisito de calidad de RF24 del `Plan_de_Gestion_de_la_Calidad.pdf` (restauración completa en menos de 30 minutos).
- Formato de la especificación de CU17 (el `.docx` se usó como plantilla de estilos) y del diseño de CU16 y CU20; decisiones en `DECISIONS.md` como propuestas pendientes de aprobación (DEC-164 a DEC-168).
- El código ya integrado de CU23 (sobre de la sesión, DEC-162), `Configuracion`, `Servidor.crear` y la ventana del administrador (DEC-136).

## Decisiones que tomé cuando la IA preguntó

- Que CU24 crea copias y las lista; restaurar desde la aplicación queda fuera (se hace a mano, con el procedimiento del diseño).
- Que la copia es solo de la base de datos; las imágenes de CU09 quedan como cuestión abierta.
- Que el volcado lo hace `mysqldump`, como preveía el PUD.
- Que las copias se guardan en una carpeta configurable del servidor y no se descargan en el cliente.

## Qué se generó

- `docs/casos-de-uso/CU24/CU24_Crear_copia_de_seguridad.docx` y `.pdf` (versión 0.1).
- `docs/diseno/CU24/CU24_Diseno.md`: capas, volcado y almacén, protocolo y mensajes, cambios en código existente, procedimiento de restauración (prueba del Plan de calidad), trazabilidad y 48 casos de prueba.
- Las decisiones DEC-164 a DEC-168 con su fila en el historial de `DECISIONS.md`.

La IA comprobó con el MySQL 8.4 de desarrollo que la orden de `mysqldump` propuesta funciona sin el privilegio `PROCESS` y que, si falla (contraseña incorrecta), deja un fichero vacío, lo que justifica el fichero `.parcial` de DEC-166.

## Qué he revisado yo

[Pendiente: revisar que la especificación, el diseño y las decisiones son coherentes entre sí y con lo acordado, y que los supuestos están marcados entre corchetes.]
