# Guía rápida de versionado

**Versión:** 1.0 · **Fecha:** 07/12/2026 · **Decisión asociada:** DEC-098 (pendiente de aprobación)

## 1. Formato

Los números de versión tienen la forma `X.Y.Z`, y se leen así:

| Número | Cuándo sube | Qué pasa con los demás |
|---|---|---|
| **X** | Con cada **release** (fin de bloque) | Y y Z vuelven a 0 |
| **Y** | Con cada **caso de uso cerrado** | Z no cambia |
| **Z** | Con cada **hotfix** | — |

Hay **una sola versión** para todo el proyecto: el producto y los módulos `padre`, `comun`, `servidor` y `cliente` llevan el mismo número. No se usa `-SNAPSHOT`.

## 2. Ejemplo

| Suceso | Versión |
|---|---|
| Release del Bloque 1 | 1.0.0 |
| Se cierra el primer CU del Bloque 2 | 1.1.0 |
| Se cierra el segundo CU del Bloque 2 | 1.2.0 |
| Hotfix sobre la 1.2.0 | 1.2.1 |
| Se cierra otro CU | 1.3.0 |
| Release del Bloque 2 | 2.0.0 |
| Se cierra el primer CU del Bloque 3 | 2.1.0 |

Las releases siguientes serán la 3.0.0 (fin del Bloque 3) y la 4.0.0 (fin del Bloque 4).

## 3. Cuándo se cambia el número

- **Un CU se cierra** cuando sus issues (padre, servidor y cliente) están cerradas y sus PR mergeados en `develop`.
- El número se asigna **por orden de cierre**, no por el número de iteración: el primer CU que se cierra tras una release es el `X.1.0`, el siguiente el `X.2.0`.
- El cambio de versión se hace **solo en un PR de cierre** (`build/cierre-CUxx`), con el nuevo número en los `pom.xml` (`padre`, `comun`, `servidor`, `cliente`). Los PR de funcionalidad no tocan las versiones.
- **La release** la prepara quien lleve la release (rama `release/vX.0.0`): pone `X.0.0` en los `pom.xml`, y tras el merge a `main` se crea el tag `vX.0.0` y la release de GitHub.
- **Un hotfix** (rama `hotfix/...` desde `main`) sube Z, se mergea en `main` y en `develop`, y lleva su propio tag `vX.Y.Z`.

## 4. Pasos del PR de cierre de un CU

1. Partir de `develop` actualizado: `git checkout develop` y `git pull origin develop`.
2. Crear la rama: `git checkout -b build/cierre-CUxx`.
3. Calcular el número nuevo: tomar la última versión de `develop` y sumar 1 a Y.
4. Cambiar la versión en los cuatro `pom.xml` (y las referencias a la versión del padre y de `comun` en los módulos).
5. Comprobar con `mvn clean verify`.
6. Commit: `build(CUxx): versión X.Y.0 (#n)`.
7. PR hacia `develop` con `Closes` de la issue padre.

## 5. Dónde se anota

- La ficha del caso de uso lleva en «Versión prevista» el número esperado, que se confirma al cerrar el CU.
- `DECISIONS.md` conserva la historia de cambios de esta guía.
