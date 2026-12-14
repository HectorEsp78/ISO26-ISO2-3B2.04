# Guía rápida de versionado

**Versión:** 2.1 · **Fecha:** 12/12/2026 · **Decisión asociada:** DEC-098

> La profesora ha indicado que **la versión 1.0.0 es la que se entrega al final del proyecto**. Hasta entonces, todo va en `0.Y.Z`: el 0 indica que el producto aún no está terminado. Esta versión de la guía sustituye a la 1.0 (una sola versión, con la 1.0.0 en la primera release).

## 1. Formato

Los números de versión tienen la forma `X.Y.Z` (Semantic Versioning):

| Número | Significado | En este proyecto |
|---|---|---|
| **X** (MAJOR) | Producto terminado y entregado | `0` durante todo el desarrollo. Pasa a `1` solo en la entrega final (`1.0.0`) |
| **Y** (MINOR) | Funcionalidad nueva | Sube en las releases (padre) y al cerrar iteraciones (módulos). Puede pasar de 9: `0.10.0`, `0.20.0` |
| **Z** (PATCH) | Corrección de errores | Solo en una rama `release/*` o `hotfix/*` |

## 2. Dos números de versión

| | Dónde está | Empieza en | Cuándo sube |
|---|---|---|---|
| **Pom padre** (producto) | `<version>` del `pom.xml` raíz y `<version>` dentro de `<parent>` en `comun`, `servidor` y `cliente` | `0.1.0` (primera release) | **+0.1.0 en cada release**, en la rama `release/*`. Es el número del tag |
| **Módulos** | `<version>` de `comun/pom.xml`, `servidor/pom.xml` y `cliente/pom.xml`, y la dependencia de `comun` en el `<dependencyManagement>` del `pom.xml` raíz | `0.1.0` (It1) | **+0.1.0 al cerrar una iteración que modifica ese módulo**, en el PR de cierre |

- Tras publicar una release, el padre de `develop` pasa a la siguiente versión con `-SNAPSHOT` (por ejemplo, `0.3.0-SNAPSHOT`), en una rama `chore/version-0.Y.0-SNAPSHOT`.
- Un módulo que la iteración no toca **no sube**. Por eso los módulos pueden tener números distintos (`comun` 0.8.0 y `cliente` 0.9.0, por ejemplo).
- En la **entrega final**, el padre y los tres módulos pasan a **`1.0.0`**.
- `-SNAPSHOT` solo se usa en el padre y en los `<parent>` de los módulos, y se quita en la rama `release/*`. La versión propia de los módulos nunca lo lleva.
- Antes de la 1.0.0 no se usa el MAJOR: un cambio incompatible en `comun` o en el protocolo de sockets sube el MINOR y se anota en el PR.

## 3. Releases previstas

Siguen el Plan de Gestión de la Configuración:

| Release (padre) | Casos de uso | Módulos al publicarla* |
|---|---|---|
| `v0.1.0` (publicada) | CU12, CU13, CU06, CU10, CU09 | `0.5.0` |
| `v0.2.0` (publicada) | CU01, CU02, CU03, CU08, CU14, CU15, CU22 | `0.12.0` |
| `v0.3.0` (publicada) | CU04, CU05, CU07, CU11, CU16, CU21 | `0.18.0` |
| `v0.4.0` | CU17, CU18 | `0.20.0` |
| **`v1.0.0`** (entrega final) | CU19, CU20, CU23, CU24 | **`1.0.0`** |

\* Si cada iteración toca los tres módulos, como ha pasado hasta ahora. Los números de los módulos se asignan **por orden de cierre** de las iteraciones, no por el número de CU.

## 4. Ejemplo

| Suceso | Padre | comun | servidor | cliente |
|---|---|---|---|---|
| Release `v0.1.0` (Bloque 1) | 0.1.0 | 0.5.0 | 0.5.0 | 0.5.0 |
| Se cierra CU01 (toca los tres) | 0.1.0 | 0.6.0 | 0.6.0 | 0.6.0 |
| Se cierra CU02 (toca los tres) | 0.1.0 | 0.7.0 | 0.7.0 | 0.7.0 |
| Se cierra un CU que solo toca `cliente` | 0.1.0 | 0.7.0 | 0.7.0 | 0.8.0 |
| Release `v0.2.0` | **0.2.0** | 0.7.0 | 0.7.0 | 0.8.0 |
| Hotfix sobre la `v0.2.0` en `servidor` | **0.2.1** | 0.7.0 | **0.7.1** | 0.8.0 |
| Entrega final `v1.0.0` | **1.0.0** | **1.0.0** | **1.0.0** | **1.0.0** |

## 5. Pasos del PR de cierre de una iteración

Una iteración (un CU) se cierra cuando sus issues (padre, servidor y cliente) están cerradas y sus PR integrados en `develop` con el CI en verde. Justo después se hace **un PR pequeño de cierre**, de uno en uno (DEC-095), para que dos cierres no choquen en los pom.

1. Partir de `develop` actualizado: `git switch develop` y `git pull origin develop`.
2. Crear la rama: `git switch -c build/cierre-CUxx`.
3. Subir **+0.1.0** en el `<version>` de **cada módulo que haya tocado el CU**. Si sube `comun`, cambiar también su dependencia en el `<dependencyManagement>` del `pom.xml` raíz.
4. **No tocar el padre** (ni el `pom.xml` raíz ni los `<parent>`).
5. Comprobar con `mvn clean install`.
6. Commit: `build(CUxx): cierre de la iteración, módulos 0.Y.0 (#n)`.
7. PR hacia `develop` con `Closes` de la issue padre.

## 6. Release

Se hace al terminar los CU de una release de la tabla 3, cuando sus PR de cierre ya están en `develop`.

1. Rama `release/0.Y.0` desde `develop`.
2. Quitar el `-SNAPSHOT` del **padre**: `<version>` del `pom.xml` raíz y los 3 `<parent>`. Los módulos no cambian.
3. `mvn clean install`, commit `build(release): versión 0.Y.0` y PR `release/0.Y.0` → `main`, aprobado por otro miembro del equipo. En la rama solo se corrigen errores, y cada corrección sube el PATCH.
4. Tras el merge, desde `main` actualizado: `git tag -a v0.Y.0 -m "…"`, `git push origin v0.Y.0` y crear la release de GitHub.
5. PR `release/0.Y.0` → `develop`, para que `develop` tenga el padre nuevo y las correcciones.
6. PR `chore/version-0.Y.0-SNAPSHOT` → `develop`, con el padre y los 3 `<parent>` en la siguiente versión.

**Entrega final:** igual, con la rama `release/1.0.0`, pero en ella pasan a `1.0.0` el padre, **los tres módulos** y la dependencia de `comun`.

## 7. Hotfix

1. Rama `hotfix/0.Y.Z` desde `main`: se corrige y se sube el PATCH del padre y del módulo afectado.
2. PR a `main`. Tras el merge, tag `v0.Y.Z` desde `main`.
3. PR `hotfix/…` → `develop`, **después** de que el de `main` esté integrado. Si hay conflicto en los pom, se resuelve quedándose con las versiones de `develop`, que son más altas.

## 8. Errores típicos

- Usar `1.x` antes de la entrega final, en el padre o en un módulo.
- Subir el padre al cerrar una iteración (solo sube en las releases) o no subirlo en la release.
- Subir un módulo que la iteración no ha tocado, o no subir uno que sí ha tocado.
- Olvidar la dependencia de `comun` en el `pom.xml` raíz: el build sigue usando la versión anterior.
- Hacer dos PR de cierre a la vez (chocan en los pom) o crear el tag desde `develop`.

## 9. Dónde se anota

- La ficha del caso de uso (su issue) lleva en el título la versión de módulo de su iteración, que se confirma al cerrar el CU. Por ejemplo, CU02 es `módulo v0.7.0`.
- `DECISIONS.md` (DEC-098) conserva la historia de cambios de esta guía.
