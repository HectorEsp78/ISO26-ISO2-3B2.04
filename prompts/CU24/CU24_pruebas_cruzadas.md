# CU24 · Pruebas cruzadas de la copia de seguridad (uso de IA)

- **Herramienta:** opencode (asistente de IA con la skill `pruebas-cu`), 15/12/2026.
- **Implementación del CU24:** Héctor Espinosa Navarro.

## Prompt

> /pruebas-cu CU24

Contexto aplicado:

- La skill `pruebas-cu`, el diseño de CU24 (`docs/diseno/CU24/CU24_Diseno.md`), `DECISIONS.md`
  (`DEC-164` a `DEC-168`, `DEC-033`, `DEC-060`, `DEC-096`) y el código del CU24 ya fusionado en `develop`.
- Auditoría de huecos sobre los 64 casos existentes (`CP-CU24-01` a `64`): no se reescribe ni se
  duplica ninguno; solo se añaden casos nuevos donde faltaba cobertura o una regla del diseño no
  tenía test.
- La aprobación de la tabla de casos nuevos (`CP-CU24-65` a `69`) antes de escribirlos.

## Qué hizo la IA

- Ejecutó `mvn clean verify` en `comun`, `servidor` y `cliente` y comparó los 64 casos con las líneas
  y ramas sin cubrir de los paquetes del CU24.
- Escribió 5 casos nuevos en las clases de test existentes, sin Mockito y sin tocar el código de
  producción ni `pom.xml`:
  - `CP-CU24-65` (`AlmacenCopiasTest.carpetaDeSoloLectura`): carpeta existente sin permiso de
    escritura → `COPIA_FALLIDA`, `DESTINO_NO_ESCRIBIBLE` (rama de `AlmacenCopias.java:93`).
  - `CP-CU24-66` (`ServidorCopiasSeguridadTest.listarSinSesion`): `LISTAR_COPIAS_SEGURIDAD` sin sesión
    → `ERROR;SESION_NO_VALIDA` (CREAR ya estaba cubierto por `CP-CU24-53`).
  - `CP-CU24-67` (`AlmacenCopiasTest.publicarSinPermisoDeEscritura`): no se puede publicar el
    `.parcial` → `COPIA_FALLIDA`, `DESTINO_NO_ESCRIBIBLE`, y el temporal sigue ahí (catch de
    `AlmacenCopias.java:133-135`).
  - `CP-CU24-68` (`FabricaServicioCopiasSeguridadTest.puertoCero`): puerto `0` →
    `IllegalArgumentException` (rama `puerto < 1`).
  - `CP-CU24-69` (`FabricaServicioCopiasSeguridadTest.valoresPorDefecto`): propiedades vacías o en
    blanco → socket `localhost:5050`.
- Los dos casos de permisos usan `Assumptions` (solo POSIX y sin root) y restauran los permisos en un
  `finally` para que `@TempDir` pueda borrar la carpeta.

## Resultados

- `mvn clean verify` en verde en los tres módulos, sin fallos.
- CU24: 69 tests; 67 en verde y 2 omitidos en Windows (`CP-CU24-65` y `CP-CU24-67`, por `Assumptions`).
- Cobertura de ramas con toda la suite: `comun` 92.80 %, `servidor` 90.94 %, `cliente` 94.57 %
  (mínimo 75 %, `DEC-033` / `DEC-060`).
- La única clase del CU24 que mejora en este entorno es `FabricaServicioCopiasSeguridad` (ramas sin
  cubrir 2 → 0); `AlmacenCopias` sigue igual porque los casos POSIX se omiten en Windows.

## Qué he revisado yo

- Que ningún caso nuevo duplica un `CP-CU24-01…64` y que cada uno indica el hueco concreto.
- Que los tests nuevos no modifican el código de producción ni los tests existentes.
- Que los omitidos lo son solo por la falta de POSIX en Windows y no por un fallo.

## Observaciones

- `RN-09` (solo el administrador) se cumple de forma provisional: no hay mecanismo de denegación por
  rol en CU24.
- Restauración: verificación manual según `CU24_Diseno.md` §5 (fuera del alcance de la aplicación,
  `DEC-164`).
- «Sin espacio»: no cubierto (no testeable de forma fiable en unitarias).
- «Ruta inválida» y nombre nulo/vacío/caracteres especiales: sin comportamiento documentado más allá
  de `CP-CU24-05/07/36/37/49`.
- `FA-09` se cita en el test `CP-CU24-53`, pero no aparece en `CU24_Diseno.md`.
- Ningún defecto nuevo.
