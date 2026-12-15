# DECISIONS.md

## Registro de decisiones del proyecto

Este documento recoge las decisiones adoptadas por el equipo durante el desarrollo del proyecto de la asignatura **Ingeniería del Software II**. Su objetivo es mantener un histórico de las elecciones realizadas, las razones que las motivaron y servir como referencia para futuras decisiones.

---

## DEC-001: Nombramiento del coordinador del proyecto

**Fecha:** 15/10/2026

### Decisión
Se designa a **Héctor Espinosa Navarro** como coordinador del proyecto.

### Justificación
El repositorio inicial del proyecto ya había sido configurado por el coordinador y el equipo consideró adecuada su designación para centralizar la organización y seguimiento del trabajo.

### Estado
✅ Aprobada

---

## DEC-002: Uso de cuentas institucionales de la UCLM

**Fecha:** 15/10/2026

### Decisión
Todo el trabajo relacionado con el proyecto se realizará utilizando las cuentas institucionales proporcionadas por la UCLM.

### Justificación
Facilita la colaboración entre los integrantes del equipo y garantiza la disponibilidad de las herramientas corporativas necesarias.

### Estado
✅ Aprobada

---

## DEC-003: Herramienta de Inteligencia Artificial

**Fecha:** 15/10/2026

### Decisión
Se utilizará **GitHub Copilot** como herramienta principal de asistencia basada en inteligencia artificial.

### Justificación
Todos los integrantes disponen de acceso a la herramienta mediante las cuentas institucionales y ofrece integración directa con el entorno de desarrollo seleccionado.

### Estado
✅ Aprobada

---

## DEC-004: Entorno de desarrollo

**Fecha:** 15/10/2026

### Decisión
Se utilizará **Visual Studio Code** como entorno de desarrollo principal.

### Justificación
Es una herramienta ampliamente utilizada, compatible con GitHub Copilot y adecuada para el desarrollo del proyecto.

### Estado
✅ Aprobada

---

## DEC-005: Lenguaje de programación

**Fecha:** 15/10/2026

### Decisión
El proyecto se desarrollará en **Java**.

### Justificación
Es el lenguaje especificado en el enunciado y documentación de la práctica.

### Estado
✅ Aprobada

---

## DEC-006: Herramienta de modelado y diagramación

**Fecha:** 15/10/2026

### Decisión
Se utilizará **Visual Paradigm** para la elaboración de diagramas y modelos del sistema.

### Justificación
Permite la creación y mantenimiento de diagramas UML y facilita la documentación del proyecto.

### Estado
✅ Aprobada

---

## DEC-007: Sistema de control de versiones

**Fecha:** 15/10/2026

### Decisión
Se empleará **Git** junto con **GitHub** para la gestión del código fuente y la colaboración del equipo.

### Justificación
Es la herramienta establecida en la asignatura y facilita el control de cambios y el trabajo colaborativo.

### Estado
✅ Aprobada

---

## DEC-008: Canal oficial de comunicación

**Fecha:** 15/10/2026

### Decisión
El equipo utilizará **Microsoft Teams** como medio principal de comunicación.

### Justificación
Centraliza las reuniones, mensajes y coordinación del equipo en una única plataforma.

### Estado
✅ Aprobada

---

## DEC-009: Gestión documental

**Fecha:** 15/10/2026

### Decisión
La wiki del repositorio será el repositorio principal de documentación del proyecto.

### Justificación
Permite mantener centralizados los documentos, actas, diagramas y demás información relevante del proyecto.

### Estado
✅ Aprobada

---

## DEC-010: Almacenamiento de actas y diagramas

**Fecha:** 15/10/2026

### Decisión
Todas las actas de reunión y diagramas elaborados durante el proyecto se almacenarán en la wiki del repositorio.

### Justificación
Facilita la consulta histórica y la trazabilidad de las decisiones y diseños realizados.

### Estado
✅ Aprobada

---

## DEC-011: Frecuencia de reuniones

**Fecha:** 15/10/2026

### Decisión
El equipo realizará una reunión de seguimiento semanal.

### Justificación
Permite realizar un control continuo del avance del proyecto y resolver incidencias de forma temprana.

### Estado
✅ Aprobada

---

## DEC-012: Horario habitual de reuniones

**Fecha:** 15/10/2026

### Decisión
Las reuniones semanales se celebrarán los **martes a las 11:30 horas**.

### Justificación
Es el horario consensuado por todos los miembros del equipo.

### Estado
✅ Aprobada

---

## DEC-013: Correspondencia entre requisitos y casos de uso

**Fecha:** 15/10/2026

### Decisión
Cada requisito funcional deberá estar asociado a un caso de uso identificado y documentado.

### Justificación
Garantiza la trazabilidad entre requisitos y funcionalidad implementada.

### Estado
✅ Aprobada

---

## DEC-014: Información mínima de los casos de uso

**Fecha:** 15/10/2026

### Decisión
Todos los casos de uso deberán documentarse incluyendo como mínimo:

- Identificador del requisito.
- Nombre del caso de uso.
- Actor asociado.
- Prioridad.
- Fase correspondiente.

### Justificación
Asegura uniformidad en la documentación y facilita el seguimiento del desarrollo.

### Estado
✅ Aprobada

---

## DEC-015: Gestión de tareas mediante Issues

**Fecha:** 15/10/2026

### Decisión
Las tareas del proyecto se gestionarán mediante **GitHub Issues**.

### Justificación
Permite registrar, asignar, priorizar y realizar seguimiento del trabajo pendiente.

### Estado
✅ Aprobada

---

## DEC-016: Reparto inicial de áreas funcionales

**Fecha:** 15/10/2026

### Decisión
Se establece el siguiente reparto inicial de trabajo:

- **Carla Dacuña Fernández:** casos de uso asociados al actor *Paciente*.
- **Álvaro Braojos:** casos de uso asociados al actor *Médico*.
- **Pablo Pardo Sánchez:** casos restantes de *Paciente* y casos pendientes de *Médico*.
- **Óscar Carrasco Ramírez:** casos de uso de *Personal Administrativo*.
- **Héctor Espinosa Navarro:** casos de uso de *Administrador del Sistema* y *Personal Administrativo*.

### Justificación
Permite distribuir el trabajo desde las primeras fases del proyecto y equilibrar la carga entre los integrantes.

### Estado
✅ Aprobada

---
## DEC-017: proyecto Maven con padre, servidor y cliente

**Fecha:** 19/10/2026

### Decisión
Se toma la decision de crear el proyecto maven con una estructura de padre, cliente y servidor.


### Justificación
Permite compartir el proyecto sin que haya errores de compatibilidad entre los diferentes programadores.

### Estado
✅ Aprobada

---

## DEC-018: Finalización de requisitos antes de documentar casos de uso

**Fecha:** 20/10/2026

### Decisión
La documentación detallada de los casos de uso comenzará únicamente cuando la especificación de requisitos esté completada y revisada.

### Justificación
Los casos de uso dependen directamente de los requisitos funcionales. Completar previamente los requisitos evitará inconsistencias y retrabajo.

### Estado
✅ Aprobada

---

## DEC-019: Gestión formal de restricciones del proyecto

**Fecha:** 20/10/2026

### Decisión
Las restricciones del proyecto se registrarán mediante una incidencia específica dentro del repositorio.

### Justificación
Permite mantener trazabilidad, revisión y seguimiento de las restricciones identificadas durante el proyecto.

### Estado
✅ Aprobada

---

## DEC-020: Responsable del diagrama general de casos de uso

**Fecha:** 20/10/2026

### Decisión
Se designa a **Héctor Espinosa Navarro** como responsable de elaborar el diagrama general de casos de uso.

### Justificación
Centralizar esta tarea favorece la coherencia entre actores, relaciones y casos de uso del sistema.

### Estado
✅ Aprobada

---

## DEC-021: Responsable de la priorización de casos de uso

**Fecha:** 20/10/2026

### Decisión
Se designa a **Carla Dacuña Fernández** como responsable de realizar la priorización de los casos de uso.

### Justificación
La existencia de una única responsable facilita la aplicación homogénea de los criterios de prioridad establecidos por el equipo.

### Estado
✅ Aprobada

---

## DEC-022: Responsable de las tablas de planificación del PUD

**Fecha:** 20/10/2026

### Decisión
Se designa a **Alberto Calvo de Mora Riballo** como responsable de elaborar las tablas de planificación requeridas para el Proceso Unificado de Desarrollo (PUD).

### Justificación
La planificación requiere una preparación específica basada en los casos de uso documentados y priorizados. Se acuerda asignar esta responsabilidad de forma explícita.

### Estado
✅ Aprobada

---

## DEC-023: Mantenimiento de la estructura documental de la Wiki

**Fecha:** 20/10/2026

### Decisión
Se mantendrá actualizada la estructura de enlaces de la documentación de la wiki para garantizar la correcta navegación entre índices, reuniones y documentos relacionados.

### Justificación
Se detectaron errores en la navegación entre actas, lo que dificultaba el acceso a la documentación histórica del proyecto.

### Estado
✅ Aprobada

---

### DEC-024: Prioridad de la documentación sobre la implementación

**Fecha:** 10/11/2026

#### Decisión

La finalización de toda la documentación correspondiente a la primera entrega tendrá prioridad sobre el inicio de las tareas de implementación del sistema.

#### Justificación

La documentación de planificación, requisitos, casos de uso, gestión de configuración, gestión de calidad y diagramas constituye el entregable principal de la primera evaluación y debe completarse antes de comenzar el desarrollo.

#### Estado

✅ Aprobada

---

### DEC-025: Contenido mínimo del documento de Gestión de Calidad

**Fecha:** 10/11/2026

#### Decisión

El documento de Gestión de Calidad deberá incluir:

- Características de calidad relevantes para el sistema.
- Requisitos de calidad identificados para el proyecto.
- Criterios de evaluación y validación.
- Aspectos relacionados con la calidad del producto.
- Aspectos relacionados con la calidad del proceso.

#### Justificación

Se acordó unificar criterios sobre el contenido del documento tomando como referencia el material visto en las sesiones de teoría.

#### Estado

✅ Aprobada

---

### DEC-026: Sincronización obligatoria entre diagramas y documentación

**Fecha:** 10/11/2026

#### Decisión

Todos los diagramas del proyecto deberán mantenerse sincronizados con la documentación de requisitos y casos de uso vigente.

#### Justificación

Evita inconsistencias entre el modelo del sistema y la documentación funcional utilizada durante el desarrollo y las entregas.

#### Estado

✅ Aprobada

---

### DEC-027: Centralización de la documentación del proyecto

**Fecha:** 10/11/2026

#### Decisión

Se centralizará la elaboración y mantenimiento de la documentación con el fin de preservar la coherencia de formato, terminología y criterios de redacción.

#### Justificación

Una documentación homogénea facilita la revisión de las entregas y mejora la mantenibilidad de la información del proyecto.

#### Estado

✅ Aprobada

---

### DEC-028: Mantenimiento obligatorio del registro de decisiones

**Fecha:** 10/11/2026

#### Decisión

El archivo `DECISIONS.md` deberá actualizarse de forma continua para registrar todas aquellas decisiones que tengan impacto en la organización, desarrollo o documentación del proyecto.

#### Justificación

Permite mantener trazabilidad de las decisiones tomadas y facilita la incorporación de nuevos miembros o la revisión histórica del proyecto.

#### Estado

✅ Aprobada

---

### DEC-029: Posposición de la asignación definitiva de tareas de implementación

**Fecha:** 10/11/2026

#### Decisión

La asignación definitiva de responsabilidades para la fase de implementación se realizará una vez completada y validada la documentación de la primera entrega.

#### Justificación

La organización del desarrollo depende de la versión final de requisitos, casos de uso y planificación, por lo que se considera prematuro fijar responsabilidades definitivas antes de finalizar dicha documentación.

#### Estado

✅ Aprobada

---

## DEC-030: Tecnologías base de la arquitectura del sistema

**Fecha:** 17/11/2026

### Decisión

Se establece la siguiente pila tecnológica para el desarrollo del sistema:

- JavaFX para la interfaz de usuario.
- MySQL como sistema gestor de bases de datos.
- Maven para la gestión del proyecto y sus dependencias.
- Arquitectura cliente-servidor.

### Justificación

Estas tecnologías forman parte de los requisitos y directrices establecidos para el desarrollo del proyecto y permiten una integración adecuada con la arquitectura definida.

### Estado

✅ Aprobada

---

## DEC-031: Inclusión del script de inicialización de base de datos

**Fecha:** 17/11/2026

### Decisión

El repositorio deberá incluir un script SQL destinado a la creación de la base de datos y a la carga de los datos iniciales necesarios para la ejecución del sistema.

### Justificación

Facilita la configuración del entorno de desarrollo y asegura que todos los integrantes trabajen sobre una estructura de datos común y reproducible.

### Estado

✅ Aprobada

---

## DEC-032: Estrategia de inicio de la implementación

**Fecha:** 17/11/2026

### Decisión

La implementación comenzará por **CU12 Gestionar pacientes** (RF12), en la iteración 1 de la fase de Elaboración, siguiendo el orden de iteraciones del Plan de Desarrollo (PUD). El trabajo se divide en dos sub-issues, una para el servidor y otra para el cliente, desarrolladas en las ramas `feature/CU12-servidor` y `feature/CU12-cliente`.

Los siguientes casos de uso se abordarán en el orden fijado por el PUD, una iteración por caso de uso.

### Justificación

CU12 es la base de los demás casos de uso: sin pacientes registrados no se pueden gestionar citas, solicitudes de pruebas ni informes. Empezar por él permite validar pronto la arquitectura cliente-servidor, la comunicación por sockets y la conexión con MySQL.

### Estado

✅ Aprobada

---

## DEC-033: Flujo de trabajo de desarrollo basado en incidencias

**Fecha:** 17/11/2026

### Decisión

Todo desarrollo deberá seguir el siguiente flujo de trabajo:

1. Crear una issue principal para el caso de uso con la plantilla «Caso de uso», con sus criterios de aceptación y horas estimadas, y asignarla al milestone de la iteración.
2. Crear dos sub-issues, una para el servidor y otra para el cliente, cada una con su responsable.
3. Crear la rama de cada sub-issue a partir de `develop`, con el nombre `feature/CUxx-servidor` o `feature/CUxx-cliente`.
4. Implementar la funcionalidad en esa rama, con commits según Conventional Commits que referencien la issue (`#n`).
5. Diseñar y ejecutar las pruebas unitarias y comprobar que `mvn verify` pasa en local con una cobertura de ramas de al menos el 75 %.
6. Abrir una pull request hacia `develop` con la plantilla del repositorio, enlazando la issue con `Closes #n`.
7. Integrar en `develop` cuando la PR tenga al menos una aprobación y el check `build` esté en verde, mediante *merge commit* y sin borrar la rama.

Solo las ramas `release/*` y `hotfix/*` se integran en `main`.

### Justificación

Garantiza la trazabilidad del trabajo realizado, facilita la revisión de cambios y reduce los riesgos de integración.

### Estado

✅ Aprobada

---

## DEC-034: Sincronización del repositorio local antes de comenzar nuevas tareas

**Fecha:** 17/11/2026

### Decisión

Antes de iniciar cualquier nueva tarea, cada integrante deberá actualizar su rama `develop` local y crear la nueva rama a partir de ella:

```bash
git switch develop
git pull origin develop
git switch -c feature/CUxx-modulo
```

Si `develop` avanza mientras se trabaja en una rama, se incorporarán sus cambios con `git pull origin develop` desde la propia rama antes de abrir la pull request.

### Justificación

Minimiza conflictos de integración y asegura que todo el equipo trabaje sobre la versión más reciente del código y la documentación.

### Estado

✅ Aprobada

---

## DEC-035: Creación de una estructura de pruebas asociada a los casos de uso

**Fecha:** 17/11/2026

### Decisión

Se definirá una estructura específica para almacenar los casos de prueba asociados a cada caso de uso del sistema.

### Justificación

Permite organizar la validación funcional del proyecto y mantener la trazabilidad entre requisitos, casos de uso e implementación.

### Estado

✅ Aprobada

---

## DEC-036: Conservación de prompts utilizados en desarrollo asistido por IA

**Fecha:** 17/11/2026

### Decisión

Los prompts utilizados durante el desarrollo asistido por herramientas de inteligencia artificial deberán conservarse y vincularse a los casos de uso correspondientes cuando resulte necesario para la documentación del proyecto.

### Justificación

Facilita la trazabilidad del desarrollo asistido por IA y permite justificar la generación de determinados artefactos o soluciones.

### Estado

✅ Aprobada

---

## DEC-037: Uso de documentación editable durante la fase de trabajo

**Fecha:** 17/11/2026

### Decisión

Durante la elaboración de documentación extensa, el equipo utilizará documentos editables compartidos para el trabajo colaborativo, incorporando posteriormente la versión consolidada al repositorio oficial del proyecto.

### Justificación

Facilita la edición simultánea por varios miembros del equipo y simplifica la consolidación de cambios antes de su publicación definitiva.

### Estado

✅ Aprobada

---

## DEC-038: Coordinación de la primera versión funcional

**Fecha:** 17/11/2026

### Decisión

La planificación de desarrollo del equipo se orientará a disponer de una primera versión funcional del sistema antes de ampliar funcionalidades secundarias.

### Justificación

Permite validar tempranamente la arquitectura seleccionada, detectar problemas de integración y servir como base para iteraciones posteriores.

### Estado

✅ Aprobada

---

## DEC-039: Comunicación cliente-servidor mediante sockets

**Fecha:** 17/11/2026

### Decisión

El cliente y el servidor se comunicarán mediante **sockets TCP** (`java.net.Socket` y `java.net.ServerSocket`), con un protocolo de texto propio:

- Cada mensaje ocupa una línea codificada en UTF-8.
- Una petición tiene la forma `OPERACION;argumento1;argumento2;...`.
- Una respuesta empieza por `OK` o `ERROR`, seguida de sus datos separados por `;`.
- El servidor atiende a cada cliente en un hilo independiente.

La operación `PING` (respuesta `OK;PONG`) se usa para comprobar la conexión. Cada caso de uso añadirá sus propias operaciones.

### Alternativas consideradas

Una API REST sencilla. Se descarta porque añadiría un servidor HTTP y una librería JSON sin aportar nada a los objetivos de la asignatura.

### Justificación

Los sockets no necesitan dependencias externas, dejan clara la separación entre cliente y servidor que pide la profesora y el protocolo de texto es fácil de probar con JUnit.

### Estado

✅ Aprobada

---

## DEC-042: Estados de la cita

**Fecha:** 23/11/2026

### Decisión

En CU13 la cita tendrá dos estados: `PROGRAMADA` y `CANCELADA`. El estado `REALIZADA` lo incorporará CU10 (Registrar realización de prueba).

### Justificación

Limita el modelo a lo que cubre RF13 y evita sobreingeniería. Los estados posteriores se añadirán cuando su caso de uso los necesite.

### Estado

✅ Aprobada

---

## DEC-043: Criterio de solape de citas

**Fecha:** 23/11/2026

### Decisión

No se admiten dos citas `PROGRAMADA` solapadas en el mismo recurso (sala o equipo) ni para el mismo paciente. Dos citas se solapan si el inicio de cada una es anterior al fin de la otra; si una termina justo cuando empieza la otra, no se solapan.

La comprobación se realiza en el servidor y debe ser atómica, de forma que dos peticiones simultáneas no puedan crear citas solapadas.

### Justificación

Evita las dobles reservas, que es el principal riesgo de la iteración 2 según el PUD.

### Estado

✅ Aprobada

---

## DEC-044: Horario de citación provisional

**Fecha:** 23/11/2026

### Decisión

Hasta que existan las agendas de los médicos (CU14), las citas deberán empezar y terminar de lunes a viernes entre las 08:00 y las 20:00.

### Alternativas consideradas

No comprobar el horario. Se descarta porque permitiría citas a cualquier hora del día.

### Justificación

CU13 se desarrolla antes que CU14 y necesita una regla temporal. Se sustituirá por las agendas en la iteración 10.

### Estado

✅ Aprobada

---

## DEC-045: Reprogramar modifica la misma cita

**Fecha:** 23/11/2026

### Decisión

La reprogramación actualiza la fecha, la hora o el recurso de la cita existente y conserva su identificador. No crea una cita nueva ni guarda un historial de reprogramaciones.

### Justificación

Simplicidad y trazabilidad de la cita. RF13 no exige historial de cambios y se podrá añadir más adelante si hace falta.

### Estado

✅ Aprobada

---

## DEC-046: Cancelación lógica con motivo obligatorio

**Fecha:** 23/11/2026

### Decisión

Cancelar una cita la deja en estado `CANCELADA` con un motivo obligatorio (máximo 255 caracteres). La cita no se borra y su hueco queda libre.

### Justificación

Conserva el histórico para la auditoría (CU19), los informes de cancelaciones y las estadísticas posteriores. Es coherente con la baja lógica de pacientes de CU12.

### Estado

✅ Aprobada

---

## DEC-047: Catálogo de pruebas y recursos de ejemplo

**Fecha:** 23/11/2026

### Decisión

Hasta que el administrador pueda configurar los tipos de prueba y los recursos, CU13 usará una lista de ejemplo (tipo de prueba con su duración estimada, y recursos) cargada en el script SQL inicial (DEC-031).

### Justificación

La configuración del sistema llega en una iteración posterior y CU13 necesita esos datos para asignar citas.

### Estado

✅ Aprobada

---

## DEC-048: Citas pendientes de un paciente dado de baja

**Fecha:** 23/11/2026

### Decisión

Al dar de baja a un paciente, sus citas `PROGRAMADA` pasarán a `CANCELADA` con el motivo «Baja del paciente», en lugar de eliminarse. Esta decisión sustituye a RN-04 y FA-07 de la especificación de CU12, que deberán actualizarse.

### Alternativas consideradas

Eliminar las citas pendientes, como indica RN-04 de CU12. Se descarta porque borra datos que la auditoría y los informes necesitan y contradice la cancelación lógica de DEC-046.

### Justificación

Mantiene una única forma de tratar las citas y conserva el histórico que necesitan la auditoría (CU19) y los informes. Es coherente con DEC-046.

### Estado

✅ Aprobada

---

## DEC-049: Asignación individual y completa de casos de uso por integrante

**Fecha:** 24/11/2026

### Decisión

Se modifica la organización del trabajo por fases (sustituyendo el reparto anterior de DEC-016) para que cada integrante desarrolle de forma individual e íntegra **4 casos de uso** (uno de cada uno de los cuatro niveles de prioridad, sumando los 24 casos de uso del sistema). Asimismo, cada miembro será responsable de abrir sus propias incidencias (*issues*) y *Pull Requests* asociadas a sus casos de uso.

### Justificación

Evita dependencias y tiempos de espera entre los miembros del equipo al avanzar entre fases, permitiendo trabajar en paralelo desde el inicio y reflejando de forma clara e individual la contribución de cada integrante en el repositorio.

### Estado

✅ Aprobada

---

## DEC-050: Actualización del Plan de Desarrollo (PUD) mediante anexo o nueva versión

**Fecha:** 24/11/2026

### Decisión

Se conservará la planificación original del PUD en la wiki sin eliminarla y se incorporará una nueva versión o anexo justificando la reorganización del trabajo e indicando en las tablas el responsable individual asignado a cada caso de uso.

### Justificación

Permite mantener la trazabilidad respecto a la planificación inicial entregada y documentar formalmente los ajustes realizados por motivos de calendario y coordinación del equipo.

### Estado

✅ Aprobada

---

## DEC-051: Omisión de diagramas individuales en la fase de análisis

**Fecha:** 24/11/2026

### Decisión

En la fase de análisis no se elaborarán diagramas UML individuales para cada caso de uso, utilizándose únicamente los diagramas generales del sistema ya definidos.

### Justificación

Siguiendo las indicaciones de la profesora, los diagramas generales son suficientes para el alcance del proyecto y evitar diagramas redundantes por caso de uso agiliza el avance hacia la fase de implementación.

### Estado

Sustituida por la DEC-094

---

## DEC-052: Validación mediante pruebas cruzadas entre integrantes

**Fecha:** 24/11/2026

### Decisión

El diseño y la ejecución de las pruebas de cada caso de uso se realizarán de forma cruzada por un integrante distinto al responsable de su implementación.

### Justificación

Aumenta la objetividad en la verificación funcional, facilita la detección temprana de errores que el propio desarrollador podría pasar por alto y asegura una revisión mutua del código.

### Estado

✅ Aprobada

---

## DEC-053: Estandarización mediante uso de un prompt común

**Fecha:** 24/11/2026

### Decisión

El equipo acordará y utilizará un *prompt* base común durante el desarrollo asistido por inteligencia artificial para la generación de artefactos e implementación.

### Justificación

Garantiza homogeneidad en la estructura, estilo de código y documentación generada por todos los miembros del equipo.

### Estado

✅ Aprobada

---

## DEC-054: Organización en parejas rotativas para el trabajo teórico

**Fecha:** 24/11/2026

### Decisión

Para el segundo trabajo de la parte teórica (3 problemas), el equipo de 6 integrantes se dividirá en **3 parejas** que trabajarán de forma rotativa en cada paso de los problemas, aplicando el mismo flujo de trabajo con repositorio e incidencias utilizado en las prácticas.

### Justificación

Permite distribuir equitativamente la carga de trabajo entre todos los miembros del grupo y asegura que todas las parejas participen en la resolución de los distintos problemas antes de la entrega del 15 de diciembre.

### Estado

✅ Aprobada

---
## DEC-055: Datos del paciente y sus validaciones

**Fecha:** 25/11/2026

### Decisión

Se concretan los formatos del apartado 8 de la especificación de CU12. Antes de validar se eliminan los espacios del principio y del final de cada campo, y el DNI/NIE y la tarjeta sanitaria se pasan a mayúsculas.

| Campo | Obligatorio | Único | Validación |
|---|---|---|---|
| DNI / NIE | Sí | Sí | DNI: 8 dígitos y letra de control. NIE: X, Y o Z, 7 dígitos y letra de control (X=0, Y=1, Z=2). La letra es la de la posición *número mod 23* en `TRWAGMYFPDXBNJZSQVHLCKE`. |
| Tarjeta sanitaria | Sí | Sí | Código CIP del SNS: exactamente 16 caracteres, letras mayúsculas o dígitos. |
| Nombre | Sí | No | Entre 1 y 50 caracteres. Letras (incluidas tildes y ñ), espacios, guion y apóstrofo. |
| Apellidos | Sí | No | Entre 1 y 100 caracteres, con los mismos caracteres que el nombre. |
| Fecha de nacimiento | No | No | Fecha válida, no posterior a hoy y no anterior al 01/01/1900. |
| Sexo | No | No | `HOMBRE` o `MUJER`. |
| Teléfono | Sí | No | 9 dígitos y el primero es 6, 7, 8 o 9. |
| Correo electrónico | No | No | Como máximo 100 caracteres, con el formato `usuario@dominio.ext`. |
| Dirección | No | No | Como máximo 200 caracteres. |
| Estado | Sí | No | `ACTIVO` o `BAJA`. Lo asigna el sistema: el alta crea el paciente `ACTIVO` y la baja lo pasa a `BAJA`. |

Las validaciones las aplican tanto el cliente como el servidor con la misma clase (`ValidadorPaciente`, del módulo `comun`, DEC-058). El servidor vuelve a validar todo lo que recibe, aunque el cliente ya lo haya hecho.

### Justificación

La especificación dejaba estos formatos sin concretar y sin ellos no se pueden programar las validaciones ni diseñar los casos de prueba (clases de equivalencia y valores límite).

### Estado

✅ Aprobada

---

## DEC-056: Búsqueda de pacientes solo por DNI en la iteración 1

**Fecha:** 25/11/2026

### Decisión

En la iteración 1 la búsqueda de pacientes (flujo 6.2 de CU12) se hace únicamente por DNI/NIE y devuelve como mucho un paciente. La búsqueda por nombre o por tarjeta sanitaria se aplaza a una iteración posterior.

### Justificación

Los criterios de aceptación de CU12 solo exigen la búsqueda por DNI (CA-01 y CA-05). Limitar el alcance permite terminar la iteración en el plazo previsto.

### Estado

✅ Aprobada

---

## DEC-057: Operaciones del protocolo de sockets para CU12

**Fecha:** 25/11/2026

### Decisión

Se amplía el protocolo de la DEC-039 con estas operaciones:

| Petición | Respuesta correcta | Errores posibles |
|---|---|---|
| `ALTA_PACIENTE;<datos>` | `OK;<paciente>` | `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO`, `DNI_DUPLICADO`, `TARJETA_DUPLICADA` |
| `BUSCAR_PACIENTE;<dni>` | `OK;<paciente>` | `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO`, `PACIENTE_NO_ENCONTRADO` |
| `MODIFICAR_PACIENTE;<datos>` | `OK;<paciente>` | los del alta (salvo `DNI_DUPLICADO`), `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA` |
| `BAJA_PACIENTE;<dni>` | `OK;<paciente>` | `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO`, `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA` |

- `<datos>` son 9 campos en este orden: `dni;tarjetaSanitaria;nombre;apellidos;fechaNacimiento;sexo;telefono;correo;direccion`.
- `<paciente>` son esos 9 campos seguidos de `estado`.
- Un campo opcional vacío se envía como cadena vacía. La fecha va en formato ISO (`aaaa-mm-dd`).
- En `MODIFICAR_PACIENTE` el DNI identifica al paciente y no se puede cambiar (RN-03).
- Una respuesta de error tiene la forma `ERROR;<código>` o `ERROR;<código>;<campo>`. Los errores `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` indican en `<campo>` el nombre del campo tal y como aparece arriba (por ejemplo `ERROR;CAMPO_OBLIGATORIO;telefono`), de modo que el cliente pueda señalar qué campo falla (CA-02).
- Códigos generales: `PETICION_NO_VALIDA` (operación desconocida o número de campos incorrecto) y `ERROR_INTERNO` (fallo del servidor, por ejemplo de la base de datos).
- Carácter de escape: dentro de un campo, `\` se envía como `\\`, `;` como `\;`, el salto de línea como `\n` y el retorno de carro como `\r`.
- El servidor escucha por defecto en el puerto **5050**. El cliente abre una conexión por petición y espera la respuesta como máximo 5 segundos. El host y el puerto se pueden configurar.

### Justificación

El cliente y el servidor se desarrollan por separado y necesitan un contrato cerrado. Los códigos de error permiten al cliente mostrar mensajes claros sin interpretar textos libres, y el escape evita que un `;` en la dirección rompa el mensaje.

### Estado

✅ Aprobada

---

## DEC-058: Módulo Maven `comun` compartido por cliente y servidor

**Fecha:** 25/11/2026

### Decisión

Se añade al proyecto padre de la DEC-017 un tercer módulo, `comun` (`es.uclm.esi.iso2:comun`), del que dependen el cliente y el servidor. Contiene únicamente código sin dependencias externas que deben compartir los dos:

- Las entidades de dominio que viajan por el protocolo (`Paciente`, `EstadoPaciente`).
- Las validaciones de los datos (`ValidadorPaciente`).
- La codificación del protocolo: nombres de las operaciones, códigos de error y escape de campos (`Protocolo`, `CodigoError`).

### Alternativas consideradas

Duplicar estas clases en el cliente y en el servidor. Se descarta porque obliga a mantener dos copias que acabarían siendo distintas, y precisamente el protocolo y las validaciones tienen que coincidir en los dos extremos.

### Justificación

Garantiza que el cliente y el servidor validan igual y hablan el mismo protocolo, y permite probar ese código una sola vez.

### Estado

✅ Aprobada

---

## DEC-059: Estructura del cliente JavaFX

**Fecha:** 25/11/2026

### Decisión

- El cliente usa **JavaFX 21** (21.0.13, versión LTS compatible con el Java 21 del proyecto y de la CI) con vistas FXML, y se ejecuta con `javafx-maven-plugin`.
- La pantalla y los formularios (paquete `es.uclm.esi.iso2.cliente.presentacion`) solo muestran datos y recogen lo que introduce el usuario. La lógica va en clases sin JavaFX: `GestorPacientesCliente` (validación previa y mensajes) y el servicio de pacientes.
- El acceso al servidor se hace a través de la interfaz `ServicioPacientes`, con dos implementaciones:
  - `ServicioPacientesSocket`: la real, por sockets (DEC-039 y DEC-057).
  - `ServicioPacientesEnMemoria`: aplica las mismas reglas que el servidor sin red ni base de datos. Se usa en las pruebas y para probar la interfaz sin servidor (`-Dradiodiagnostico.modo=memoria`).
- Mientras no exista CU23 (Autenticarse), el cliente arranca directamente en la pantalla de pacientes.

### Justificación

Permite desarrollar y probar el cliente antes de que el servidor esté terminado, y deja la lógica en clases que se pueden probar con JUnit sin interfaz gráfica.

### Estado

✅ Aprobada

---

## DEC-060: Cobertura de ramas obligatoria y exclusión de la capa de presentación

**Fecha:** 25/11/2026

### Decisión

- La regla de JaCoCo del proyecto padre mide la cobertura de **ramas** (`BRANCH`) con un mínimo del 75 %, como exige la DEC-033, en lugar de la cobertura de líneas.
- La comprobación pasa a ser bloqueante (`haltOnFailure` a `true`): `mvn verify`, y por tanto el check `build`, falla si un módulo no llega al mínimo.
- En el cliente se excluye del cálculo el paquete `presentacion` (controladores y vistas JavaFX), que no se puede probar con JUnit sin interfaz gráfica. Por eso esas clases no deben contener lógica (DEC-059).

### Justificación

Alinea la configuración con la Definition of Done y evita que se integre código sin el nivel de pruebas acordado, sin penalizar el código de interfaz, que se verifica manualmente.

### Estado

✅ Aprobada

---

## DEC-061: Operación para comprobar si un paciente existe y está activo

**Fecha:** 25/11/2026

### Decisión

Se añade al protocolo de la DEC-057 la operación `COMPROBAR_PACIENTE`, a petición del responsable de CU13, que necesita saber si un paciente existe y está activo antes de darle una cita:

| Petición | Respuesta correcta | Errores posibles |
|---|---|---|
| `COMPROBAR_PACIENTE;<dni>` | `OK;ACTIVO` u `OK;BAJA` | `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO`, `PACIENTE_NO_ENCONTRADO` |

- La respuesta solo incluye el estado, no los datos personales del paciente.
- En el cliente, `ServicioPacientes` ofrece `comprobar(dni)`, que devuelve el estado, y `estaActivo(dni)`, que devuelve `false` si el paciente no existe o está de baja. Los demás errores (DNI no válido, sin conexión…) se lanzan como excepción y no se confunden con «no activo».
- La pantalla de pacientes incluye un botón «Comprobar» que solo informa del resultado, sin mostrar la ficha.
- El servidor de CU12 deberá atender esta operación.

### Alternativas consideradas

Que CU13 use `BUSCAR_PACIENTE`. Se descarta porque devuelve todos los datos del paciente cuando solo se necesita su estado, lo que va contra la confidencialidad (apartado 10 de la especificación de CU12).

### Justificación

Da a CU13, y a cualquier otro caso de uso que trabaje con pacientes, una forma única y sencilla de comprobar el paciente, sin duplicar la lógica ni exponer datos innecesarios.

### Estado

✅ Aprobada

---

## DEC-062: Modelo de la cita y sus estados

**Fecha:** 25/11/2026

### Decisión

Se concretan los datos del apartado 8 de la especificación de CU13. La cita y lo que viaja con ella por el protocolo (`Cita`, `EstadoCita`, `TipoPrueba`, `Recurso`) van en el módulo `comun` (DEC-058), paquete `es.uclm.esi.iso2.comun.dominio`.

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| DNI del paciente | `String` | Sí | Formato de la DEC-055. El paciente debe existir y estar `ACTIVO` (RN-01, DEC-064). |
| Tipo de prueba | `TipoPrueba` | Sí | Del catálogo de ejemplo (DEC-047). |
| Recurso | `Recurso` | Sí | De la lista de ejemplo (DEC-047). |
| Inicio | `LocalDateTime` | Sí | Posterior al momento actual (RN-02) y, con el fin, dentro del horario de la DEC-044 (RN-03). |
| Duración | `int` (minutos) | Sí | Mayor que 0. Por defecto, la del tipo de prueba. |
| Estado | `EstadoCita` | Sí | `PROGRAMADA`, `CANCELADA` o `REALIZADA`. Lo asigna el sistema: la cita se crea `PROGRAMADA`. |
| Motivo de cancelación | `String` | Solo al cancelar | Entre 1 y 255 caracteres (DEC-046). |

- El fin de la cita no se guarda como dato propio del modelo: se calcula como inicio más duración.
- Dos citas se solapan si el inicio de cada una es anterior al fin de la otra (RN-06, DEC-043).
- `TipoPrueba` tiene identificador, nombre y duración en minutos. `Recurso` tiene identificador y nombre.
- El estado `REALIZADA` se incluye ya en CU13, aunque solo lo usa CU10 (DEC-063). Esto modifica la DEC-042, que decía que lo añadiría CU10.

### Alternativas consideradas

Que CU10 añada el estado `REALIZADA` cuando lo necesite, como decía la DEC-042. Se descarta porque obligaría a dos personas a modificar la misma clase en ramas distintas y provocaría conflictos al integrar.

### Justificación

La especificación dejaba sin concretar los tipos y el lugar de las clases, y sin ellos no se puede programar ni diseñar las pruebas. Poner las entidades en `comun` sigue el mismo criterio que CU12.

### Estado

✅ Aprobada

---

## DEC-063: Interfaz del servicio de citas (`ICitaService`)

**Fecha:** 25/11/2026

### Decisión

Las reglas de negocio de las citas están en `CitaService` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.citas`), y el resto del sistema solo depende de la interfaz `ICitaService`:

| Operación | Quién la usa | Qué hace | Si falla |
|---|---|---|---|
| `asignarCita(datos)` | CU13 | Crea una cita `PROGRAMADA`. Comprueba RN-01 a RN-06. | No guarda nada. |
| `buscarCitas(dni, desde, hasta, estado)` | CU13 | Devuelve las citas que cumplen los filtros (cualquiera puede ir vacío), ordenadas por inicio. | — |
| `reprogramarCita(id, datos)` | CU13 | Cambia fecha, recurso o duración de la misma cita (DEC-045). Comprueba los solapes sin contar la propia cita (RN-07). | La cita no cambia. |
| `cancelarCita(id, motivo)` | CU13 | Pasa la cita a `CANCELADA` con su motivo (DEC-046). Solo si está `PROGRAMADA` y no ha empezado (RN-08). | La cita no cambia. |
| `listarTiposPrueba()`, `listarRecursos()` | CU13 | Catálogos de ejemplo para el formulario (DEC-047). | — |
| `obtenerCita(id)` | CU10 | Devuelve la cita con ese identificador. | `CITA_NO_ENCONTRADA`. |
| `marcarRealizada(id)` | CU10 | Pasa una cita `PROGRAMADA` a `REALIZADA`. **No** aplica RN-08. | La cita no cambia. |
| `marcarCancelada(id, motivo)` | CU10 | Pasa una cita `PROGRAMADA` a `CANCELADA` con su motivo. **No** aplica RN-08. | La cita no cambia. |
| `cancelarCitasPendientes(dni, motivo)` | CU12 | Al dar de baja a un paciente, pasa todas sus citas `PROGRAMADA` a `CANCELADA` con el motivo «Baja del paciente» (DEC-048). Devuelve cuántas ha cancelado. | No cambia ninguna. |

- `datos` es un objeto `DatosCita` con lo que introduce el usuario: DNI, tipo de prueba, recurso, inicio y duración. Se llama así para no confundirlo con la solicitud de CU06.
- Los errores se lanzan como `CitaException` con un código de la DEC-065.
- CU10 y CU12 llaman a sus operaciones desde el propio servidor; no necesitan mensajes de socket.

### Alternativas consideradas

Que CU10 reutilice `cancelarCita`. Se descarta porque RN-08 solo permite cancelar citas que no han empezado, y cuando se registra una prueba la cita ya ha empezado.

### Justificación

Una sola interfaz para todas las operaciones sobre citas evita que otros casos de uso modifiquen el código de CU13 y permite que CU01, CU06, CU14 y CU15 la reutilicen más adelante.

### Estado

✅ Aprobada

---

## DEC-064: Comprobación del paciente al asignar o reprogramar una cita

**Fecha:** 25/11/2026

### Decisión

Para cumplir RN-01, `CitaService` usa la operación `comprobar(dni)` de CU12 (DEC-061):

- Si el paciente no existe, la cita se rechaza con `PACIENTE_NO_ENCONTRADO`.
- Si está de baja (`BAJA`), se rechaza con `PACIENTE_DE_BAJA`.
- Si está `ACTIVO`, se siguen comprobando las demás reglas.

El cliente puede usar `estaActivo(dni)` de `ServicioPacientes` para avisar antes de enviar, pero el servidor lo vuelve a comprobar siempre.

Mientras el servidor de CU12 no ofrezca esta operación, `CitaService` recibe en su constructor el objeto que hace la comprobación, y en las pruebas se usa una versión simulada con DNI de ejemplo (uno activo, uno de baja y uno que no existe).

### Alternativas consideradas

Usar `BUSCAR_PACIENTE`. Se descarta por el mismo motivo que en la DEC-061: devuelve datos personales que CU13 no necesita.

### Justificación

Reutiliza la operación que CU12 ya ofrece para este fin y permite desarrollar y probar CU13 sin esperar a que el servidor de CU12 esté terminado.

### Estado

✅ Aprobada

---

## DEC-065: Operaciones del protocolo de sockets para CU13

**Fecha:** 25/11/2026

### Decisión

Se amplía el protocolo de la DEC-039, con el mismo formato, escape y puerto que la DEC-057:

| Petición | Respuesta correcta |
|---|---|
| `ASIGNAR_CITA;<datos>` | `OK;<cita>` |
| `BUSCAR_CITAS;<dni>;<desde>;<hasta>;<estado>` | `OK;<n>;<cita1>;<cita2>…` |
| `REPROGRAMAR_CITA;<id>;<idRecurso>;<inicio>;<duracion>` | `OK;<cita>` |
| `CANCELAR_CITA;<id>;<motivo>` | `OK;<cita>` |
| `LISTAR_TIPOS_PRUEBA` | `OK;<n>;<id>;<nombre>;<duracion>…` |
| `LISTAR_RECURSOS` | `OK;<n>;<id>;<nombre>…` |

- `<datos>` son 5 campos en este orden: `dni;idTipoPrueba;idRecurso;inicio;duracion`.
- `<cita>` son 9 campos: `id;dni;idTipoPrueba;idRecurso;inicio;duracion;fin;estado;motivo`.
- En `BUSCAR_CITAS` un filtro vacío significa «sin filtro». Las fechas van en ISO (`aaaa-mm-dd`) y la fecha y hora en ISO (`aaaa-mm-ddThh:mm`).
- Gracias al escape de la DEC-057, el motivo de cancelación puede contener `;` o saltos de línea.
- Los nombres de las operaciones van en una clase `ProtocoloCitas` del módulo `comun`.

Códigos de error (se añaden a `CodigoError`; los marcados con * ya existen):

| Código | Cuándo |
|---|---|
| `CAMPO_OBLIGATORIO`* / `CAMPO_NO_VALIDO`* | Falta un dato o tiene mal formato (indica el campo, CA-02). Incluye duración ≤ 0 y motivo vacío o de más de 255 caracteres. |
| `PACIENTE_NO_ENCONTRADO`* / `PACIENTE_DE_BAJA`* | RN-01 (DEC-064). |
| `FECHA_PASADA` | El inicio es anterior al momento actual (RN-02). |
| `FUERA_DE_HORARIO` | La cita no empieza y termina dentro del horario de la DEC-044 (RN-03). |
| `SOLAPE_RECURSO` / `SOLAPE_PACIENTE` | Choca con otra cita `PROGRAMADA` del recurso o del paciente (RN-04, RN-05). El error indica con qué cita choca. |
| `CITA_NO_ENCONTRADA` | No existe una cita con ese identificador. |
| `CITA_NO_MODIFICABLE` | La cita no está `PROGRAMADA` o, al reprogramar o cancelar, ya ha empezado (RN-08). |

### Justificación

Mantiene un único formato de protocolo en todo el sistema y deja a CU13 un contrato cerrado entre cliente y servidor, como hizo CU12.

### Estado

✅ Aprobada

---

## DEC-066: Tablas de citas y control de solapes

**Fecha:** 25/11/2026

### Decisión

- Se añaden al script SQL (DEC-031) las tablas `tipo_prueba`, `recurso` y `cita`, con los datos de ejemplo de la DEC-047.
- La tabla `cita` guarda también la hora de fin (`fin`) para poder consultar los solapes directamente, con índices por recurso y por paciente.
- La comprobación de solape y el guardado de la cita se hacen en **una sola transacción**, bloqueando las citas afectadas (`SELECT … FOR UPDATE`), para que dos peticiones a la vez no creen citas solapadas (DEC-043).

### Alternativas consideradas

Un método `synchronized` en `CitaService`. Es más sencillo y válido con un único servidor, pero deja de funcionar si algún día hay más de uno.

### Justificación

Garantiza RN-04 y RN-05 aunque dos administrativos asignen citas al mismo tiempo.

### Estado

✅ Aprobada

---

## DEC-067: Enlace entre la cita y la solicitud

**Fecha:** 25/11/2026

### Decisión

La cita de CU13 no guarda ninguna referencia a la solicitud. Es la solicitud (CU06) la que guarda el identificador de su cita. CU10 obtiene la cita desde la solicitud con `obtenerCita(id)` (DEC-063).

### Alternativas consideradas

Que la cita guarde el identificador de la solicitud. Se descarta porque en CU13 todavía no existen las solicitudes (llegan en CU06) y obligaría a cambiar el modelo de la cita ya especificado.

### Justificación

Mantiene la cita tal y como está especificada en CU13 y deja el enlace en el caso de uso que crea la solicitud. Corrige el supuesto de la especificación de CU10 de que «la cita se obtiene de la solicitud».

### Estado

✅ Aprobada

---

## DEC-068: Modelo del informe y de la imagen diagnóstica

**Fecha:** 26/11/2026

### Decisión

Se concretan los datos del apartado 8 de la especificación de CU09. `Informe`, `EstadoInforme`, `ImagenDiagnostica` y `FormatoImagen` van en el módulo `comun` (DEC-058), paquete `es.uclm.esi.iso2.comun.dominio`, y sus validaciones en `ValidadorInforme`, que usan igual el cliente y el servidor (DEC-055).

Antes de validar se eliminan los espacios del principio y del final de los textos.

**Informe**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| Prueba | `long` | Sí | Prueba `REALIZADA` de CU10 de un paciente del médico (RN-01, RN-02). Única: un informe por prueba (RN-03). |
| DNI del paciente | `String` | Automático | Se copia de la prueba al crear el informe; permite buscar por DNI sin consultar CU10 (el DNI no cambia, RN-03 de CU12). |
| Médico autor | `String` | Sí | Identificador provisional del médico (DEC-072). |
| Hallazgos | `String` | Sí | Entre 1 y 4000 caracteres. |
| Conclusión | `String` | Sí | Entre 1 y 1000 caracteres. |
| Estado | `EstadoInforme` | Sí | `BORRADOR` o `FINALIZADO`. Lo asigna el sistema: el informe se crea `BORRADOR`. |
| Fecha de creación | `LocalDateTime` | Automático | La asigna el servidor. |
| Fecha de finalización | `LocalDateTime` | Solo al finalizar | La asigna el servidor; vacía mientras es `BORRADOR`. |

**Imagen diagnóstica**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| Prueba | `long` | Sí | Prueba de CU10 de un paciente del médico. |
| Nombre de fichero | `String` | Sí | Entre 1 y 100 caracteres, sin separadores de ruta (`/` ni `\`). |
| Formato | `FormatoImagen` | Sí | `JPG` o `PNG`. DICOM solo se simula tras la interfaz de almacenamiento (DEC-071). |
| Tamaño | `int` (bytes) | Sí | Entre 1 byte y 5 MB (5 242 880 bytes). |
| Fecha de alta | `LocalDateTime` | Automático | La asigna el servidor. |

- El tamaño máximo es de **5 MB** y no de 10 MB como proponía el apartado 8 de la especificación, porque la imagen viaja codificada en una sola línea del protocolo (DEC-070). Esto concreta el valor entre corchetes de la RN-07.
- La imagen pertenece a la prueba, no al informe (RN-08). El contenido no se guarda en la base de datos (DEC-071).

### Alternativas consideradas

Mantener los 10 MB. Se descarta porque en base64 la línea llegaría a unos 14 MB, demasiado para un protocolo de texto de una sola línea por petición.

### Justificación

La especificación dejaba estos formatos y longitudes entre corchetes y sin ellos no se pueden programar las validaciones ni diseñar los casos de prueba (clases de equivalencia y valores límite).

### Estado

✅ Aprobada

---

## DEC-069: Interfaces del servicio de informes y de sus colaboradores

**Fecha:** 26/11/2026

### Decisión

Las reglas de negocio de los informes están en `InformeService` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.informes`) y el resto del sistema solo depende de la interfaz `IInformeService`:

| Operación | Qué hace | Si falla |
|---|---|---|
| `crearInforme(idMedico, idPrueba, hallazgos, conclusion)` | Crea un informe `BORRADOR`. Comprueba RN-01 a RN-04. | No guarda nada. |
| `editarInforme(idMedico, idInforme, hallazgos, conclusion)` | Cambia hallazgos y conclusión del mismo informe, solo si es `BORRADOR` (RN-05). | El informe no cambia. |
| `finalizarInforme(idMedico, idInforme)` | Pasa un informe `BORRADOR` a `FINALIZADO` con su fecha y pide el aviso al paciente (RN-06). | El informe no cambia. |
| `buscarInformes(idMedico, dni, idPrueba, desde, hasta, estado)` | Devuelve los informes del médico que cumplen los filtros (cualquiera puede ir vacío), ordenados por fecha de creación de más reciente a más antigua. | — |
| `obtenerInforme(idMedico, idInforme)` | Devuelve un informe del médico. | `INFORME_NO_ENCONTRADO`. |
| `adjuntarImagen(idMedico, idPrueba, nombre, formato, contenido)` | Valida y guarda una imagen asociada a la prueba (RN-07, RN-08). | No guarda nada. |
| `listarImagenes(idMedico, idPrueba)` | Devuelve los datos de las imágenes de la prueba, sin su contenido. | — |
| `obtenerImagen(idMedico, idImagen)` | Devuelve los datos y el contenido de una imagen. | `IMAGEN_NO_DISPONIBLE` si falta el fichero. |

Los errores se lanzan como `InformeException` con un código de la DEC-070.

`InformeService` recibe en su constructor las interfaces de las que depende. Así se puede desarrollar y probar sin que CU10 y CU02 estén integrados (plan v2.0, apartado 8.1):

- `IConsultaPruebas` (la ofrece CU10): `obtenerPrueba(idPrueba)` devuelve `DatosPrueba` con `idPrueba`, `dniPaciente`, `idMedicoSolicitante` y `estado` (`REALIZADA` o `CANCELADA`), o lanza `PRUEBA_NO_ENCONTRADA`. Los nombres son provisionales: CU10 es quien define esta interfaz y habrá que acordarlos con su responsable.
- `INotificador` (la ofrece CU02): `avisarInformeDisponible(dniPaciente, idInforme)`. Hasta It7 hay una versión simulada que solo registra el aviso. Si falla, el informe queda `FINALIZADO` igualmente (FA-11) y el fallo se registra.
- `IAlmacenImagenes`: guarda y recupera el contenido de las imágenes (DEC-071).

### Alternativas consideradas

Que `InformeService` consulte directamente las tablas de pruebas de CU10. Se descarta porque ata CU09 al esquema de otro caso de uso y obliga a esperar a que exista.

### Justificación

Una sola interfaz por caso de uso evita que otros modifiquen el código de CU09 y permite que CU03 (historial) la reutilice más adelante. Las interfaces de CU10 y CU02 permiten trabajar en paralelo.

### Estado

✅ Aprobada

---

## DEC-070: Operaciones del protocolo de sockets para CU09

**Fecha:** 26/11/2026

### Decisión

Se amplía el protocolo de la DEC-039 con el mismo formato, escape y puerto que la DEC-057:

| Petición | Respuesta correcta |
|---|---|
| `CREAR_INFORME;<idMedico>;<idPrueba>;<hallazgos>;<conclusion>` | `OK;<informe>` |
| `EDITAR_INFORME;<idMedico>;<idInforme>;<hallazgos>;<conclusion>` | `OK;<informe>` |
| `FINALIZAR_INFORME;<idMedico>;<idInforme>` | `OK;<informe>` |
| `BUSCAR_INFORMES;<idMedico>;<dni>;<idPrueba>;<desde>;<hasta>;<estado>` | `OK;<n>;<informe1>;<informe2>…` |
| `OBTENER_INFORME;<idMedico>;<idInforme>` | `OK;<informe>` |
| `SUBIR_IMAGEN;<idMedico>;<idPrueba>;<nombre>;<formato>;<contenido>` | `OK;<imagen>` |
| `LISTAR_IMAGENES;<idMedico>;<idPrueba>` | `OK;<n>;<imagen1>;<imagen2>…` |
| `OBTENER_IMAGEN;<idMedico>;<idImagen>` | `OK;<imagen>;<contenido>` |

- `<informe>` son 9 campos: `id;idPrueba;dni;idMedico;hallazgos;conclusion;estado;fechaCreacion;fechaFinalizacion`.
- `<imagen>` son 6 campos: `id;idPrueba;nombre;formato;tamano;fechaAlta`.
- `<contenido>` es el contenido de la imagen en base64, en una sola línea.
- Las fechas con hora van en ISO (`aaaa-mm-ddThh:mm`) y las de los filtros de búsqueda en ISO (`aaaa-mm-dd`). En `BUSCAR_INFORMES` un filtro vacío significa «sin filtro».
- Gracias al escape de la DEC-057, los hallazgos y la conclusión pueden contener `;` y saltos de línea.

Códigos de error (se añaden a `CodigoError`; los marcados con * ya existen):

| Código | Cuándo |
|---|---|
| `CAMPO_OBLIGATORIO`* / `CAMPO_NO_VALIDO`* | Falta un dato o tiene mal formato; indica el campo (CA-02). Incluye textos demasiado largos. |
| `PRUEBA_NO_ENCONTRADA` | No existe la prueba (CA-03). |
| `PRUEBA_NO_REALIZADA` | La prueba no está `REALIZADA` (RN-01, CA-03). |
| `PRUEBA_NO_PERMITIDA` | La prueba no es de un paciente del médico (RN-02, CA-04). |
| `INFORME_YA_EXISTE` | Ya hay un informe para esa prueba (RN-03, CA-05); el error indica su identificador. |
| `INFORME_NO_ENCONTRADO` | No existe el informe, o no es de un paciente del médico. |
| `INFORME_NO_EDITABLE` | El informe está `FINALIZADO` (RN-05, CA-06). |
| `IMAGEN_FORMATO_NO_VALIDO` | El formato no es `JPG` ni `PNG` (CA-08). |
| `IMAGEN_DEMASIADO_GRANDE` | El contenido supera 5 MB (CA-08). |
| `IMAGEN_NO_DISPONIBLE` | La imagen está registrada pero su fichero no existe (CA-10). |

- Hoy el tercer campo de un error es un `CampoPaciente`. Se generaliza a un texto libre («detalle») que pueda ser el nombre de un campo o un identificador. Este cambio en `Respuesta` y `CodigoError` (módulo `comun`) afecta también a CU12 y CU13 y se hará de acuerdo con sus responsables.

### Justificación

El cliente y el servidor se desarrollan por separado y necesitan un contrato cerrado. Los códigos de error permiten mostrar mensajes claros sin interpretar textos libres.

### Estado

✅ Aprobada

---

## DEC-071: Almacenamiento de las imágenes

**Fecha:** 26/11/2026

### Decisión

- El contenido de cada imagen se guarda como un fichero en una carpeta del servidor (`radiodiagnostico.imagenes`, por defecto `imagenes/`), con el nombre `<idImagen>.<extension>`. Nunca se usa el nombre que envía el cliente para construir la ruta.
- En MySQL solo se guardan sus datos y la referencia (DEC-072).
- El acceso al almacenamiento se hace a través de la interfaz `IAlmacenImagenes` (`guardar`, `leer`), con dos implementaciones: `AlmacenImagenesEnDisco` y `AlmacenImagenesEnMemoria` para las pruebas.
- DICOM solo se simula: un almacén DICOM real sería otra implementación de la misma interfaz y no forma parte de esta iteración.
- Si el fichero no existe al leerlo, se responde `IMAGEN_NO_DISPONIBLE` y el resto de la consulta sigue funcionando (FA-09).
- Al subir una imagen se guarda primero el fichero y después la fila en la base de datos; si esta falla, se borra el fichero.

### Alternativas consideradas

Guardar la imagen en la base de datos (`LONGBLOB`). Se descarta porque engorda la base de datos y complica el script SQL y las copias.

### Justificación

Es lo habitual con imágenes médicas y deja preparada la integración con DICOM (CU20) sin tocar el servicio.

### Estado

✅ Aprobada

---

## DEC-072: Tablas de informes e imágenes y control de concurrencia

**Fecha:** 26/11/2026

### Decisión

- Se añaden al script SQL (DEC-031) las tablas `informe` e `imagen`:

| Tabla | Columnas |
|---|---|
| `informe` | `id`, `id_prueba` (**UNIQUE**), `dni_paciente`, `id_medico`, `hallazgos`, `conclusion`, `estado`, `fecha_creacion`, `fecha_finalizacion`. Índices por `dni_paciente` y por `id_medico`. |
| `imagen` | `id`, `id_prueba`, `nombre_fichero`, `formato`, `tamano`, `fecha_alta`. Índice por `id_prueba`. |

- La restricción `UNIQUE` sobre `id_prueba` garantiza la RN-03 aunque dos médicos creen el informe a la vez: el segundo recibe `INFORME_YA_EXISTE`.
- Editar y finalizar son actualizaciones condicionadas al estado (`UPDATE … WHERE id = ? AND estado = 'BORRADOR'`). Si no cambia ninguna fila, se responde `INFORME_NO_EDITABLE`, de modo que no se puede finalizar dos veces ni editar un informe ya finalizado.
- El aviso al paciente se pide después de confirmar la transacción de finalizar.
- **Identificación provisional del médico:** hasta que exista CU23, todas las peticiones de CU09 llevan el identificador del médico (texto de 1 a 20 caracteres) como primer campo. El servidor no lo verifica contra ninguna sesión. Con CU23 se sustituirá por el identificador de sesión, sin cambiar el resto del mensaje (RN-09).

### Alternativas consideradas

Un método `synchronized` en `InformeService`. Es más sencillo, pero deja de proteger si algún día hay más de un servidor.

### Justificación

Garantiza una única versión de cada informe sin depender del código de la aplicación y deja preparado el paso a CU23.

### Estado

✅ Aprobada

---

## DEC-073: Estructura del cliente de CU09

**Fecha:** 26/11/2026

### Decisión

El cliente de CU09 sigue la estructura de la DEC-059:

- **Presentación** (`es.uclm.esi.iso2.cliente.presentacion`): `PantallaBusquedaInformes`, `FormularioInforme` y `VisorImagenes`, con FXML. Solo muestran datos y recogen lo que escribe el usuario, sin lógica.
- **Lógica** (`es.uclm.esi.iso2.cliente.logica`): `GestorInformesCliente` valida antes de enviar (campos obligatorios, longitudes, formato y tamaño de la imagen) y traduce los códigos de error de la DEC-070 en mensajes claros.
- **Servicio** (`es.uclm.esi.iso2.cliente.servicio`): la interfaz `ServicioInformes` con `ServicioInformesSocket` (real) y `ServicioInformesEnMemoria` (aplica las mismas reglas sin red, para probar la interfaz y las pruebas JUnit).
- Las imágenes se muestran con `ImageView` a partir de los bytes recibidos. Si una imagen no está disponible, se muestra un aviso en su lugar.
- Las pantallas no ofrecen editar ni finalizar un informe `FINALIZADO`; el servidor lo rechaza igualmente (CA-06).
- La cobertura de ramas del 75 % excluye el paquete `presentacion` (DEC-060).

### Justificación

Permite desarrollar y probar el cliente antes de que el servidor esté terminado y mantiene la misma estructura en todos los casos de uso.

### Estado

✅ Aprobada

---

## DEC-074: Modelo de la prueba y de la incidencia

**Fecha:** 26/11/2026

### Decisión

Se concretan los datos del apartado 8 de la especificación de CU10. `Prueba`, `Incidencia`, `EstadoPrueba` y `TipoIncidencia` van en el módulo `comun` (DEC-058), paquete `es.uclm.esi.iso2.comun.dominio`, y sus validaciones en `ValidadorPrueba`, que usan igual el cliente y el servidor (DEC-055). Antes de validar se eliminan los espacios del principio y del final de los textos.

**Prueba**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| Solicitud | `long` | Sí | Debe existir en CU06 y tener una cita `PROGRAMADA` (DEC-067). Solo puede haber una prueba por solicitud (RN-05). |
| DNI del paciente | `String` | Automático | Se copia de la solicitud. Formato de la DEC-055. |
| Médico | `String` | Sí | Médico que registra la prueba. De 1 a 20 caracteres, como en la DEC-072: llega en cada petición y no se verifica hasta que exista CU23. |
| Estado | `EstadoPrueba` | Automático | `REALIZADA` o `CANCELADA`. Lo asigna el sistema según la operación. |
| Fecha y hora de realización | `LocalDateTime` | Solo si `REALIZADA` | No posterior al momento actual (CA-09). Vacía si está `CANCELADA`. |
| Observaciones | `String` | No | Como máximo 1000 caracteres. |
| Motivo de cancelación | `String` | Solo si `CANCELADA` | Entre 1 y 255 caracteres (igual que DEC-046). Vacío si está `REALIZADA`. |
| Fecha de registro | `LocalDateTime` | Automático | La asigna el servidor. |

**Incidencia**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| Prueba | `long` | Automático | Prueba a la que pertenece. |
| Tipo | `TipoIncidencia` | Sí | `TECNICA`, `PACIENTE`, `MATERIAL` u `OTRA`. |
| Descripción | `String` | Sí | Entre 1 y 500 caracteres. |
| Fecha y hora | `LocalDateTime` | Automático | La asigna el servidor al guardarla. |

- Una prueba `REALIZADA` lleva fecha de realización y no lleva motivo; una `CANCELADA` lleva motivo y no lleva fecha. Cualquier otra combinación es inválida.
- Una prueba puede tener 0 o más incidencias.
- Un paciente es «del médico» si el médico es el solicitante de la solicitud (RN-02). Es el mismo criterio que usa CU09 (DEC-068). El médico solicitante no se guarda en la prueba: se obtiene de la solicitud.

### Alternativas consideradas

Guardar un identificador numérico de paciente. Se descarta porque en el sistema el paciente se identifica por su DNI (DEC-055, DEC-062) y así CU09 puede buscar por DNI sin depender de las tablas de CU12.

### Justificación

La especificación dejaba sin concretar los tipos, las longitudes y el lugar de las clases, y sin ellos no se pueden programar las validaciones ni diseñar los casos de prueba (clases de equivalencia y valores límite). Poner las entidades en `comun` sigue el criterio de CU12, CU13 y CU09.

### Estado

✅ Aprobada

---

## DEC-075: Interfaces del servicio de pruebas (`IPruebaService` e `IConsultaPruebas`)

**Fecha:** 26/11/2026

### Decisión

Las reglas de negocio de CU10 están en `PruebaService` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.pruebas`). El resto del sistema solo depende de estas dos interfaces:

**`IPruebaService`** (la usa el controlador de sockets de CU10)

| Operación | Qué hace | Si falla |
|---|---|---|
| `buscarSolicitudesPendientes(idMedico, dni)` | Devuelve las solicitudes del médico con cita `PROGRAMADA` y sin prueba. Con `dni` vacío, las de todos sus pacientes. Ordenadas por inicio de la cita. | — |
| `registrarRealizacion(idMedico, idSolicitud, fechaHora, observaciones, incidencias)` | Guarda una prueba `REALIZADA` con sus incidencias, pone la cita en `REALIZADA` (`marcarRealizada`, DEC-063) y la solicitud en `REALIZADA`. | No cambia nada (DEC-076). |
| `registrarCancelacion(idMedico, idSolicitud, motivo)` | Guarda una prueba `CANCELADA` con su motivo, pone la cita en `CANCELADA` (`marcarCancelada`, DEC-063) y la solicitud en `CANCELADA`. | No cambia nada (DEC-076). |
| `anadirIncidencia(idMedico, idPrueba, tipo, descripcion)` | Añade una incidencia a una prueba ya registrada. No cambia la prueba, la cita ni la solicitud. | No cambia nada. |
| `buscarPruebas(idMedico, dni, idSolicitud, desde, hasta, estado)` | Devuelve las pruebas del médico que cumplen los filtros (cualquiera puede ir vacío), ordenadas por fecha de registro. | — |
| `consultarPrueba(idMedico, idPrueba)` | Devuelve la prueba con sus incidencias. | `PRUEBA_NO_ENCONTRADA` o `PRUEBA_NO_PERMITIDA`. |

**`IConsultaPruebas`** (solo lectura; la usa CU09 desde el propio servidor, sin mensajes de socket). Concreta la interfaz que la DEC-069 de CU09 dejaba pendiente:

| Operación | Qué hace | Si falla |
|---|---|---|
| `obtenerPrueba(idPrueba)` | Devuelve un `DatosPrueba` con `idPrueba`, `dniPaciente`, `idMedicoSolicitante` y `estado` (`REALIZADA` o `CANCELADA`). | `PRUEBA_NO_ENCONTRADA`. |

- `DatosPrueba` es un objeto de solo lectura del paquete `es.uclm.esi.iso2.servidor.pruebas`. El `idMedicoSolicitante` se obtiene de la solicitud de CU06.
- `obtenerPrueba` no comprueba qué médico pregunta: CU09 comprueba que la prueba está `REALIZADA` y que es de un paciente del médico (RN-01, RN-02 de CU09).
- Los errores se lanzan como `PruebaException` con un código de la DEC-078.
- Las operaciones de `IPruebaService` comprueban que el paciente de la solicitud o de la prueba es del médico (RN-02).
- `PruebaService` recibe en su constructor lo que necesita de otros casos de uso: `ICitaService` (DEC-063), el servicio de solicitudes de CU06 y la comprobación del paciente de CU12 (DEC-064). Mientras no existan, en las pruebas se usan versiones simuladas.

### Alternativas consideradas

Que CU09 use las operaciones de `IPruebaService`. Se descarta porque esa interfaz también modifica datos y CU09 solo necesita saber si la prueba existe, de quién es y en qué estado está.

### Justificación

Una interfaz mínima y de solo lectura deja a CU09 un contrato estable y evita que otros casos de uso modifiquen pruebas por error.

### Estado

✅ Aprobada

---

## DEC-076: Registro de la prueba, la cita y la solicitud en una sola operación

**Fecha:** 26/11/2026

### Decisión

Registrar una prueba (realizada o cancelada) cambia tres cosas: guarda la prueba (CU10), cambia el estado de la cita (CU13) y cambia el estado de la solicitud (CU06). Deben hacerse las tres o ninguna (RN-07). El orden es:

1. Validar los datos y comprobar la solicitud, el médico y la cita, sin cambiar nada.
2. Guardar la prueba. La restricción `UNIQUE` de `id_solicitud` impide el duplicado aunque dos peticiones lleguen a la vez (CA-05).
3. Llamar a `marcarRealizada` o `marcarCancelada` de `ICitaService`.
4. Cambiar el estado de la solicitud.

Si falla el paso 3 o el 4, se borra la prueba guardada en el paso 2 y se responde `ERROR_INTERNO`.

Si el servidor permite que los repositorios de CU06, CU10 y CU13 compartan una única transacción de MySQL, se usará esa transacción y no hará falta borrar nada.

### Alternativas consideradas

Una transacción compartida siempre. Es la solución más limpia, pero la DEC-066 hace que cada servicio gestione la suya y hay que confirmar si pueden compartirse. Se deja como mejora si es posible.

### Justificación

Garantiza que nunca queda una prueba sin su cita y su solicitud actualizadas, con el menor cambio posible en el código de los demás casos de uso. Queda un riesgo pequeño: si falla el paso 4 después de cambiar la cita, la cita queda cambiada sin prueba. Se registra en el log para corregirlo a mano.

### Estado

✅ Aprobada

---

## DEC-077: Estados de la solicitud y de la cita al registrar la prueba

**Fecha:** 26/11/2026

### Decisión

| Operación de CU10 | Prueba | Cita (CU13) | Solicitud (CU06) |
|---|---|---|---|
| `registrarRealizacion` | `REALIZADA` | `REALIZADA` | `REALIZADA` |
| `registrarCancelacion` | `CANCELADA` | `CANCELADA` con el motivo | `CANCELADA` |

- La cita se obtiene a partir de la solicitud, que guarda su identificador (DEC-067). Si la solicitud no tiene cita, o su cita no está `PROGRAMADA`, se rechaza con `SOLICITUD_SIN_CITA` (CA-03).
- CU10 no aplica la restricción RN-08 de CU13 (la cita ya ha empezado): usa `marcarRealizada` y `marcarCancelada` de la DEC-063, no `cancelarCita`.
- El estado `REALIZADA` de la cita ya lo incluye CU13 (DEC-062), por lo que CU10 no modifica el modelo de la cita. Esto sustituye lo que decían la DEC-042 y la especificación de CU10, que deberá actualizarse.
- Los nombres exactos de los estados de la solicitud los fija CU06.

### Justificación

Deja claro qué cambia cada caso de uso y que CU10 solo llama a operaciones que los demás ya ofrecen, sin tocar su código.

### Estado

✅ Aprobada

---

## DEC-078: Operaciones del protocolo de sockets para CU10

**Fecha:** 26/11/2026

### Decisión

Se amplía el protocolo de la DEC-039 con el mismo formato, escape y puerto que la DEC-057. Como en CU09 (DEC-072), todas las peticiones llevan el identificador del médico como primer campo.

| Petición | Respuesta correcta |
|---|---|
| `LISTAR_SOLICITUDES_PENDIENTES;<idMedico>;<dni>` | `OK;<n>;<pendiente1>;<pendiente2>…` |
| `REGISTRAR_PRUEBA;<idMedico>;<idSolicitud>;<fechaHora>;<observaciones>;<n>;<incidenciaNueva1>…` | `OK;<prueba>` |
| `CANCELAR_PRUEBA;<idMedico>;<idSolicitud>;<motivo>` | `OK;<prueba>` |
| `ANADIR_INCIDENCIA;<idMedico>;<idPrueba>;<tipo>;<descripcion>` | `OK;<incidencia>` |
| `BUSCAR_PRUEBAS;<idMedico>;<dni>;<idSolicitud>;<desde>;<hasta>;<estado>` | `OK;<n>;<resumen1>;<resumen2>…` |
| `OBTENER_PRUEBA;<idMedico>;<idPrueba>` | `OK;<prueba>` |

- `<pendiente>` son 7 campos: `idSolicitud;dni;nombrePaciente;tipoPrueba;prioridad;idCita;inicioCita`.
- `<incidenciaNueva>` son 2 campos: `tipo;descripcion`. `<incidencia>` son 4 campos: `id;tipo;descripcion;fechaHora`.
- `<prueba>` son 9 campos seguidos de `<n>` y de las `n` incidencias: `id;idSolicitud;dni;idMedico;estado;fechaHoraRealizacion;observaciones;motivoCancelacion;fechaRegistro;<n>;<incidencia1>…`.
- `<resumen>` son los 9 campos de la prueba, sin incidencias, más `numIncidencias`.
- Los campos opcionales vacíos se envían como cadena vacía. En `BUSCAR_PRUEBAS` un filtro vacío significa «sin filtro». Las fechas de los filtros van en ISO (`aaaa-mm-dd`) y las fechas con hora en ISO (`aaaa-mm-ddThh:mm`).
- Gracias al escape de la DEC-057, las observaciones y las descripciones pueden contener `;` o saltos de línea.
- Los nombres de las operaciones van en una clase `ProtocoloPruebas` del módulo `comun`.

Códigos de error (se añaden a `CodigoError`; los marcados con * ya existen o los define CU09 en la DEC-070):

| Código | Cuándo |
|---|---|
| `CAMPO_OBLIGATORIO`* / `CAMPO_NO_VALIDO`* | Falta un dato o tiene mal formato; indica el campo (CA-02). Incluye textos demasiado largos y tipo de incidencia desconocido. |
| `PETICION_NO_VALIDA`* / `ERROR_INTERNO`* | Operación desconocida o número de campos incorrecto; fallo del servidor. |
| `PRUEBA_NO_ENCONTRADA`* | No existe una prueba con ese identificador. |
| `PRUEBA_NO_PERMITIDA`* | La prueba es de un paciente que no es del médico (RN-02). |
| `FECHA_FUTURA` | La fecha de realización es posterior al momento actual (CA-09). |
| `SOLICITUD_NO_ENCONTRADA` | La solicitud no existe. |
| `SOLICITUD_NO_PERMITIDA` | La solicitud es de un paciente que no es del médico (RN-02, CA-04). |
| `SOLICITUD_SIN_CITA` | La solicitud no tiene una cita `PROGRAMADA` (CA-03). |
| `PRUEBA_YA_EXISTE` | La solicitud ya tiene una prueba registrada (CA-05); el error indica su identificador. |

- El tercer campo de un error es un texto libre («detalle»: nombre de un campo o un identificador), como generaliza la DEC-070.

### Justificación

Mantiene un único formato de protocolo en todo el sistema y deja a CU10 un contrato cerrado entre cliente y servidor, como hicieron CU12, CU13 y CU09. Los nombres de operaciones y errores no chocan con los de CU09.

### Estado

✅ Aprobada

---

## DEC-079: Tablas de pruebas e incidencias

**Fecha:** 26/11/2026

### Decisión

Se añaden al script SQL (DEC-031) las tablas `prueba` e `incidencia`:

| Tabla | Columnas |
|---|---|
| `prueba` | `id`, `id_solicitud` (**UNIQUE**), `dni_paciente`, `id_medico`, `estado`, `fecha_hora_realizacion`, `observaciones` (1000), `motivo_cancelacion` (255), `fecha_registro`. Índice por (`id_medico`, `dni_paciente`). |
| `incidencia` | `id`, `id_prueba` (clave ajena a `prueba`), `tipo`, `descripcion` (500), `fecha_hora`. |

- Una restricción `CHECK` exige que una prueba `REALIZADA` tenga fecha y no tenga motivo, y que una `CANCELADA` tenga motivo y no tenga fecha.
- Las claves ajenas de `id_solicitud` y `dni_paciente` se añadirán cuando existan las tablas de CU06 y CU12.
- CU09 guarda en `informe` e `imagen` el identificador de la prueba (DEC-072); la clave ajena hacia `prueba` se añadirá cuando exista esta tabla.

### Justificación

La restricción `UNIQUE` garantiza una sola prueba por solicitud (RN-05, CA-05) aunque dos peticiones lleguen a la vez, y los `CHECK` mantienen coherentes el estado y los datos aunque falle una validación.

### Estado

✅ Aprobada

---

## DEC-080: Estructura del cliente de CU10

**Fecha:** 26/11/2026

### Decisión

El cliente de CU10 sigue la estructura de la DEC-059 y de la DEC-073:

- **Presentación** (`es.uclm.esi.iso2.cliente.presentacion`), con FXML y sin lógica: `PantallaSolicitudesPendientes` (búsqueda por DNI), `FormularioPrueba` (fecha, observaciones, incidencias y botón «Cancelar prueba» con su motivo), `PantallaBusquedaPruebas` y `DetallePrueba` (con «Añadir incidencia»).
- **Lógica** (`es.uclm.esi.iso2.cliente.logica`): `GestorPruebasCliente` valida antes de enviar con `ValidadorPrueba` y traduce los códigos de error de la DEC-078 en mensajes claros.
- **Servicio** (`es.uclm.esi.iso2.cliente.servicio`): la interfaz `ServicioPruebas` con `ServicioPruebasSocket` (real) y `ServicioPruebasEnMemoria` (aplica las mismas reglas sin red, para probar la interfaz y las pruebas JUnit).
- Mientras no exista CU23, el identificador del médico se configura al arrancar el cliente (DEC-072).
- El cliente nunca accede a la base de datos (CA-13). La cobertura de ramas del 75 % excluye el paquete `presentacion` (DEC-060).

### Justificación

Permite desarrollar y probar el cliente antes de que el servidor esté terminado y mantiene la misma estructura en todos los casos de uso.

### Estado

✅ Aprobada

---

## DEC-081: Modelo de la solicitud y de la prioridad

**Fecha:** 27/11/2026

### Decisión

Se concretan los datos del apartado 8 de la especificación de CU06. `Solicitud`, `DatosSolicitud`, `FiltroSolicitudes`, `EstadoSolicitud`, `Prioridad` y `ValidadorSolicitud` van en el módulo `comun` (DEC-058), paquete `es.uclm.esi.iso2.comun.dominio`, y los usan igual el cliente y el servidor (DEC-055). Antes de validar se eliminan los espacios del principio y del final de los textos.

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| DNI del paciente | `String` | Sí | Formato de la DEC-055. El paciente debe existir y estar `ACTIVO` (RN-02, DEC-064). |
| Médico solicitante | `String` | Sí | De 1 a 20 caracteres. Mientras no exista CU23 llega en cada petición y no se verifica contra una sesión (igual que DEC-072). |
| Tipo de prueba | `int` | Sí | Del catálogo de ejemplo (DEC-047). Debe existir y estar activo (RN-03, DEC-082). |
| Indicación clínica | `String` | Sí | Entre 1 y 500 caracteres. |
| Justificación | `String` | Sí | Entre 1 y 500 caracteres. |
| Prioridad | `Prioridad` | Sí | `URGENTE`, `PREFERENTE` u `ORDINARIO`. Sin valor por defecto (RN-05). |
| Fecha de solicitud | `LocalDateTime` | Automático | La asigna el servidor al registrar (RN-06). |
| Estado | `EstadoSolicitud` | Automático | `PENDIENTE_DE_CITAR` al crear (RN-06). |
| Cita | `Long` | No | Vacía hasta que CU13 o CU15 asignen una cita (DEC-067 y DEC-087). |

- `DatosSolicitud` es un objeto de solo lectura con lo que introduce el usuario: `dniPaciente`, `idTipoPrueba`, `indicacionClinica`, `justificacion` y `prioridad`. Se llama así para no confundirlo con `DatosCita` (DEC-063) ni con `DatosPrueba` (DEC-075).
- `FiltroSolicitudes` es `(dniPaciente, estado, desde, hasta)`; cualquier campo puede ir vacío («sin filtro»). Lo usarán CU08 y CU10.
- `EstadoSolicitud` incluye ya `PENDIENTE_DE_CITAR`, `CITADA`, `REALIZADA` y `CANCELADA`, aunque CU06 solo cree la primera. Se hace así para que CU08, CU10, CU13 y CU15 no tengan que modificar la misma clase en ramas distintas (mismo criterio que DEC-062 con `REALIZADA`).
- `ValidadorSolicitud` devuelve el primer error como `ErrorCampo` (el tipo que introduce CU10 en DEC-070), con el nombre de campo de `ProtocoloSolicitudes` (DEC-084), no como `CampoPaciente`, porque estos campos no son del paciente.

### Alternativas consideradas

Usar `ErrorValidacion` y `CampoPaciente` como CU12. Se descarta porque `CampoPaciente` solo enumera los campos de un paciente y la solicitud tiene campos propios.

### Justificación

La especificación deja entre corchetes los tipos y las longitudes, y sin ellos no se pueden programar las validaciones ni diseñar los casos de prueba (clases de equivalencia y valores límite). Poner las entidades en `comun` sigue el criterio de CU12, CU13, CU09 y CU10.

### Estado

✅ Aprobada

---

## DEC-082: Catálogo de tipos de prueba con requisitos y estado activo

**Fecha:** 27/11/2026

### Decisión

CU06 necesita mostrar, antes de confirmar, la preparación previa, el uso de contraste y el consentimiento informado de cada tipo de prueba (paso 4 y CA-07), y solo ofrecer los tipos activos (RN-03). Por eso se amplía el catálogo de DEC-047 y DEC-062:

- `TipoPrueba` (módulo `comun`, paquete `dominio`) pasa de `(id, nombre, duracionMinutos)` a `(id, nombre, duracionMinutos, preparacion, requiereContraste, requiereConsentimiento, activo)`.
  - `preparacion`: texto de 0 a 500 caracteres; la cadena vacía significa «no requiere preparación».
  - `requiereContraste` y `requiereConsentimiento`: `boolean`.
  - `activo`: `boolean`. Un tipo inactivo no se puede elegir (FA-03, CA-04).
- La tabla `tipo_prueba` (DEC-066) añade las columnas `preparacion VARCHAR(500) NULL`, `requiere_contraste BOOLEAN NOT NULL DEFAULT FALSE`, `requiere_consentimiento BOOLEAN NOT NULL DEFAULT FALSE` y `activo BOOLEAN NOT NULL DEFAULT TRUE`.
- `02_datos.sql` (DEC-031) rellena esos valores para los cinco tipos de ejemplo. Son valores inventados para desarrollo, no un catálogo clínico real.
- Se añade la interfaz `ICatalogoPruebas` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.solicitudes`):

| Operación | Qué hace | Si falla |
|---|---|---|
| `listarTiposPruebaActivos()` | Devuelve los tipos con `activo = true`, ordenados por nombre. | — |
| `obtenerTipoPrueba(id)` | Devuelve el tipo con ese identificador. | `TIPO_PRUEBA_NO_ENCONTRADO`. |

- Hasta que exista CU17 (configuración del catálogo), `ICatalogoPruebas` lo implementa CU13 sobre la tabla `tipo_prueba`; `SolicitudService` lo recibe en su constructor y en las pruebas se usa una versión simulada.
- El protocolo de CU13 (DEC-065) no cambia: `LISTAR_TIPOS_PRUEBA` sigue enviando `id;nombre;duracion`. Los campos nuevos solo los usa CU06 con su propia operación (DEC-084).

### Alternativas consideradas

Crear un `TipoPruebaDetalle` aparte solo para CU06. Se descarta porque habría dos representaciones del mismo catálogo y podrían desincronizarse.

### Justificación

El catálogo es el mismo para citas y solicitudes, y ampliarlo en un solo sitio evita duplicar datos. Requiere que el responsable de CU13 actualice la construcción de `TipoPrueba` y su DAO; el contrato de CU13 no se rompe.

### Estado

✅ Aprobada

---

## DEC-083: Interfaz del servicio de solicitudes (`ISolicitudService`)

**Fecha:** 27/11/2026

### Decisión

Las reglas de negocio de CU06 están en `SolicitudService` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.solicitudes`) y el resto del sistema solo depende de la interfaz `ISolicitudService`:

| Operación | Quién la usa | Qué hace | Si falla |
|---|---|---|---|
| `crearSolicitud(idMedico, datos)` | CU06 | Crea una solicitud `PENDIENTE_DE_CITAR`. Comprueba RN-01 a RN-06. | No guarda nada. |
| `obtenerSolicitud(id)` | CU08, CU10, CU13, CU15 | Devuelve la solicitud con ese identificador. | `SOLICITUD_NO_ENCONTRADA`. |
| `buscarSolicitudes(idMedico, filtro)` | CU08, CU10 | Devuelve las solicitudes del médico que cumplen los filtros, ordenadas por fecha de solicitud de más antigua a más reciente. | — |
| `solicitudesConCita(idMedico, dni)` | CU10 | Devuelve las solicitudes del médico con cita asignada; `dni` vacío significa «todas». | — |
| `asignarCita(idSolicitud, idCita)` | CU13, CU15 | Pasa una solicitud `PENDIENTE_DE_CITAR` a `CITADA` y guarda el identificador de su cita (DEC-067). | `SOLICITUD_NO_MODIFICABLE` si ya no está pendiente. |
| `marcarRealizada(idSolicitud)` | CU10 | Pasa una solicitud `CITADA` a `REALIZADA` (DEC-077). | `SOLICITUD_NO_MODIFICABLE`. |
| `marcarCancelada(idSolicitud)` | CU10, CU08 | Pasa una solicitud `PENDIENTE_DE_CITAR` o `CITADA` a `CANCELADA` (DEC-077). | `SOLICITUD_NO_MODIFICABLE`. |

- `datos` es un `DatosSolicitud` (DEC-081); `idMedico` viaja aparte, como primer campo de la petición (DEC-072).
- Los errores se lanzan como `SolicitudException` con un código de la DEC-084.
- `SolicitudService` recibe en su constructor `ISolicitudDAO` (o `SolicitudDAO`), `IPacienteService` (CU12, DEC-061), `ICatalogoPruebas` (DEC-082) y un `Clock` para la fecha de solicitud. Así se puede desarrollar y probar sin que CU12 y CU13 estén integrados.
- CU13 y CU15 llaman a `asignarCita` desde el propio servidor, no por sockets.
- Para que CU10 deje de usar su versión provisional `SolicitudesDePrueba.SIN_CU06`, se añade un adaptador `SolicitudesDePruebaAdapter` que envuelve `ISolicitudService` y traduce `Solicitud` a `SolicitudDePrueba` (DEC-075). Con él, CU10 solo cambia la línea de `Servidor.crear` que hoy pasa `SIN_CU06`.

### Alternativas consideradas

Que CU10 siga con su interfaz `SolicitudesDePrueba` y CU06 tenga otra distinta. Se descarta porque obligaría a mantener dos contratos para los mismos datos y a duplicar consultas.

### Justificación

Una sola interfaz para todas las operaciones sobre solicitudes evita que CU07, CU08, CU10, CU13, CU14 y CU15 modifiquen el código de CU06, igual que DEC-063 con las citas y DEC-075 con las pruebas.

### Estado

✅ Aprobada

---

## DEC-084: Operaciones del protocolo de sockets para CU06

**Fecha:** 27/11/2026

### Decisión

Se amplía el protocolo de la DEC-039 con el mismo formato, escape y puerto que la DEC-057. Como en CU09 y CU10, las peticiones que lo necesitan llevan el identificador del médico.

| Petición | Respuesta correcta |
|---|---|
| `CREAR_SOLICITUD;<idMedico>;<dni>;<idTipoPrueba>;<indicacion>;<justificacion>;<prioridad>` | `OK;<solicitud>` |
| `OBTENER_SOLICITUD;<idMedico>;<idSolicitud>` | `OK;<solicitud>` |
| `BUSCAR_SOLICITUDES;<idMedico>;<dni>;<estado>;<desde>;<hasta>` | `OK;<n>;<solicitud1>;<solicitud2>…` |
| `LISTAR_TIPOS_PRUEBA_ACTIVOS` | `OK;<n>;<tipo1>;<tipo2>…` |

- `<solicitud>` son 10 campos: `id;dni;idMedico;idTipoPrueba;indicacion;justificacion;prioridad;fechaSolicitud;estado;idCita`.
- `<tipo>` son 6 campos: `id;nombre;duracion;preparacion;requiereContraste;requiereConsentimiento`. Todos los tipos devueltos están activos, por eso no se envía `activo`.
- En `BUSCAR_SOLICITUDES` un filtro vacío significa «sin filtro». Las fechas de los filtros van en ISO (`aaaa-mm-dd`) y `fechaSolicitud` en ISO (`aaaa-mm-ddThh:mm`).
- El campo `idCita` va vacío mientras la solicitud no tenga cita.
- Gracias al escape de la DEC-057, la indicación y la justificación pueden contener `;` o saltos de línea.
- Los nombres de las operaciones y de los campos van en una clase `ProtocoloSolicitudes` del módulo `comun`.

Códigos de error (se añaden a `CodigoError` en el bloque `// --- CU06 ---`; los marcados con * ya existen):

| Código | Cuándo |
|---|---|
| `CAMPO_OBLIGATORIO`* / `CAMPO_NO_VALIDO`* | Falta un dato o tiene mal formato (indica el campo, CA-02). Incluye indicación o justificación de más de 500 caracteres, prioridad desconocida e `idTipoPrueba` no numérico. |
| `PACIENTE_NO_ENCONTRADO`* / `PACIENTE_DE_BAJA`* | El paciente no existe o está de baja (RN-02, CA-03). |
| `TIPO_PRUEBA_NO_ENCONTRADO` | No existe el tipo de prueba (RN-03, CA-04). |
| `TIPO_PRUEBA_INACTIVO` | El tipo de prueba existe pero no está activo (RN-03, CA-04). |
| `SOLICITUD_NO_ENCONTRADA`* | No existe la solicitud. La define también CU10 (DEC-078): conservar una sola al integrar. |
| `SOLICITUD_NO_MODIFICABLE` | La solicitud no está en un estado que permita el cambio (DEC-087). |
| `PETICION_NO_VALIDA`* / `ERROR_INTERNO`* | Operación desconocida o número de campos incorrecto; fallo del servidor. |

- El tercer campo de un error es un texto libre («detalle»: nombre de un campo o un identificador), como generaliza la DEC-070.

### Justificación

Mantiene un único formato de protocolo en todo el sistema y deja a CU06 un contrato cerrado entre cliente y servidor, como hicieron CU12, CU13, CU09 y CU10.

### Estado

✅ Aprobada

---

## DEC-085: Tablas de solicitudes y del catálogo

**Fecha:** 27/11/2026

### Decisión

- Se añade al script SQL (DEC-031) la tabla `solicitud`:

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | `BIGINT` | `AUTO_INCREMENT`, clave primaria. |
| `dni_paciente` | `CHAR(9)` | `NOT NULL`. |
| `id_medico` | `VARCHAR(20)` | `NOT NULL`. |
| `id_tipo_prueba` | `INT` | `NOT NULL`, clave ajena a `tipo_prueba`. |
| `indicacion_clinica` | `VARCHAR(500)` | `NOT NULL`. |
| `justificacion` | `VARCHAR(500)` | `NOT NULL`. |
| `prioridad` | `VARCHAR(10)` | `NOT NULL`, `CHECK` `URGENTE`/`PREFERENTE`/`ORDINARIO`. |
| `fecha_solicitud` | `DATETIME` | `NOT NULL`. |
| `estado` | `VARCHAR(20)` | `NOT NULL DEFAULT 'PENDIENTE_DE_CITAR'`, `CHECK` de los cuatro estados. |
| `id_cita` | `BIGINT` | `NULL`, `UNIQUE`. |

- Índices por (`id_medico`, `fecha_solicitud`), por `dni_paciente` y por `estado`.
- `id_cita` es `UNIQUE` para que una cita no se asigne a dos solicitudes. No lleva clave ajena a `cita` ni `dni_paciente` a `paciente`, para no atar el esquema al de CU13 y CU12 (mismo criterio que DEC-066 y DEC-079): el servidor comprueba todo antes de guardar.
- La tabla `tipo_prueba` se amplía con las columnas de la DEC-082 y `02_datos.sql` rellena los requisitos de los tipos de ejemplo.
- Atomicidad y concurrencia:
  - `crearSolicitud` valida todo antes de insertar; si algo falla, no se guarda nada.
  - `asignarCita` es un `UPDATE … WHERE id = ? AND estado = 'PENDIENTE_DE_CITAR'`. Si no cambia ninguna fila, se responde `SOLICITUD_NO_MODIFICABLE`, de modo que una solicitud no se cita dos veces.
  - `marcarRealizada` y `marcarCancelada` son actualizaciones condicionadas al estado (`UPDATE … WHERE id = ? AND estado IN (…)`); si no cambia ninguna fila, se responde `SOLICITUD_NO_MODIFICABLE`.
  - No hace falta una transacción de varias tablas dentro de CU06. La operación que sí abarca varias tablas es el registro de la prueba de CU10 (DEC-076), que llamará a `marcarRealizada` o `marcarCancelada`; si esa llamada falla, CU10 compensa como ya describe la DEC-076.

### Alternativas consideradas

Guardar la relación cita-solicitud en la tabla `cita` en lugar de en `solicitud`. Se descarta porque la DEC-067 ya fijó que es la solicitud la que guarda el identificador de su cita.

### Justificación

La restricción `UNIQUE` sobre `id_cita` y las actualizaciones condicionadas garantizan los estados coherentes aunque dos peticiones lleguen a la vez, sin depender de `synchronized`.

### Estado

✅ Aprobada

---

## DEC-086: Estructura del cliente de CU06

**Fecha:** 27/11/2026

### Decisión

El cliente de CU06 sigue la estructura de la DEC-059, la DEC-073 y la DEC-080:

- **Presentación** (`es.uclm.esi.iso2.cliente.presentacion`), con FXML y sin lógica: `PantallaSolicitudPrueba` (búsqueda del paciente con CU12 y botón «Nueva solicitud») y `FormularioSolicitud` (selector de tipo de prueba, requisitos del tipo elegido, indicación, justificación y prioridad). Si la operación falla, el formulario sigue abierto con lo introducido (FA-07).
- **Lógica** (`es.uclm.esi.iso2.cliente.logica`): `GestorSolicitudesCliente` valida antes de enviar con `ValidadorSolicitud` y traduce los códigos de error de la DEC-084 en mensajes claros con `MensajesSolicitud` (los campos de la solicitud son texto libre, no `CampoPaciente`, así que no se reutiliza `MensajesError` de CU12).
- **Servicio** (`es.uclm.esi.iso2.cliente.servicio`): la interfaz `ServicioSolicitudes` con `ServicioSolicitudesSocket` (real) y `ServicioSolicitudesEnMemoria` (aplica las mismas reglas sin red, para probar la interfaz y las pruebas JUnit).
- `FabricaServicio` (DEC-059) añade un método `crearSolicitudes(propiedades)` que comparte el modo (`socket`/`memoria`), el host y el puerto con `crear(propiedades)`; el arranque crea los dos servicios (pacientes y solicitudes).
- El catálogo se pide al servidor con `LISTAR_TIPOS_PRUEBA_ACTIVOS`; en modo memoria se sirve un catálogo de ejemplo con los mismos cinco tipos de `02_datos.sql`.
- Mientras no exista CU23, el identificador del médico se configura al arrancar el cliente (DEC-072).
- La cobertura de ramas del 75 % excluye el paquete `presentacion` (DEC-060).

### Justificación

Permite desarrollar y probar el cliente antes de que el servidor esté terminado y mantiene la misma estructura en todos los casos de uso.

### Estado

✅ Aprobada

---

## DEC-087: Ciclo de vida de la solicitud y coordinación con otros casos de uso

**Fecha:** 27/11/2026

### Decisión

- Estados y transiciones:

| Estado inicial | Operación | Estado final | Quién |
|---|---|---|---|
| — | `crearSolicitud` | `PENDIENTE_DE_CITAR` | CU06 |
| `PENDIENTE_DE_CITAR` | `asignarCita` | `CITADA` (con `idCita`) | CU13, CU15 |
| `CITADA` | `marcarRealizada` | `REALIZADA` | CU10 |
| `PENDIENTE_DE_CITAR` o `CITADA` | `marcarCancelada` | `CANCELADA` | CU10, CU08 |

- `REALIZADA` y `CANCELADA` son estados finales.
- CU06 no ofrece modificar ni borrar una solicitud ya registrada (RN-09). Los cambios de estado se hacen solo con las operaciones de la DEC-083 que usan CU08, CU10, CU13 y CU15; CU06 no los expone por sockets.
- `asignarCita` es la única forma de rellenar `id_cita`; la cita de CU13 no guarda el identificador de la solicitud (DEC-067).
- CU07 (prueba de seguimiento) añadirá la periodicidad a la solicitud como especialización de CU06; no forma parte de esta iteración.
- **Pendiente de coordinar con CU12:** al dar de baja a un paciente (DEC-048), además de cancelar sus citas `PROGRAMADA`, deberían pasar a `CANCELADA` sus solicitudes `PENDIENTE_DE_CITAR` y `CITADA`. La solicitud no guarda motivo de cancelación (la especificación no lo pide), así que el motivo solo quedaría en la cita. Hay que acordar con el responsable de CU12 si se añade ese campo o si basta con el estado.

### Alternativas consideradas

Que CU13 escriba directamente en la tabla `solicitud`. Se descarta porque rompe la separación por casos de uso y la DEC-067.

### Justificación

Deja claro qué caso de uso cambia cada estado y evita que dos personas modifiquen la misma tabla desde códigos distintos, que es el principal riesgo al integrar CU06 con CU08, CU10, CU13 y CU15.

### Estado

✅ Aprobada

---

## DEC-088: Enlace de la cita con la solicitud al asignarla

**Fecha:** 27/11/2026

### Decisión

Se concreta cómo llega a CU13 el identificador de la solicitud que hay que enlazar con una cita. Esta decisión modifica la DEC-063, la DEC-065, la DEC-083 y la DEC-087.

- `DatosCita` (DEC-063) añade un campo `Long idSolicitud` al final. Puede ser `null`: significa que la cita no viene de una solicitud.
- La petición `ASIGNAR_CITA` (DEC-065) pasa de 5 a 6 campos: `dni;idTipoPrueba;idRecurso;inicio;duracion;idSolicitud`. El último campo vacío equivale a `null`. Hay que actualizar `ProtocoloCitas.CAMPOS_DATOS`, el cliente de CU13 y sus pruebas.
- Si `idSolicitud` no es `null`, `CitaService.asignarCita` hace lo siguiente:
  1. Comprueba que la solicitud existe y está `PENDIENTE_DE_CITAR` antes de crear la cita. Si no existe, responde `SOLICITUD_NO_ENCONTRADA`; si no está pendiente, `SOLICITUD_NO_MODIFICABLE`.
  2. Crea la cita con `guardarSinSolapes` (DEC-066).
  3. Llama a `ISolicitudService.asignarCita(idSolicitud, cita.id())` (DEC-083).
- La comprobación previa no sustituye a la actualización condicionada de CU06: si la solicitud cambia entre la comprobación y el enlace, `asignarCita` falla y se compensa la cita.
- Si el paso 3 falla después de crear la cita, se borra la cita recién creada. Si no se puede borrar, se cancela y se registra en el log para corregirlo a mano. Cuando CU06 y CU13 puedan compartir una transacción de MySQL, se usará esa transacción y no hará falta compensar (mismo criterio que DEC-076).
- `CitaService` traduce los errores de CU06 a `CitaException` con el mismo código, para que `OperacionesCitas` siga dependiendo solo de CU13 y no de CU06.
- La cita sigue sin guardar `idSolicitud` (DEC-067). El enlace se guarda solo en `solicitud.id_cita`, y `asignarCita` sigue siendo la única operación que lo rellena (DEC-087).
- Las citas que no vienen de una solicitud se crean igual que hasta ahora, con `idSolicitud` vacío. CU15 usará el mismo camino cuando asigne una cita a una solicitud.

### Alternativas consideradas

Que CU13 no enlace la cita y que el enlace lo haga siempre CU15. Se descarta porque CU13 también puede asignar una cita a una solicitud y, si no lo hace, la solicitud se queda `PENDIENTE_DE_CITAR` para siempre.

Usar una operación separada `ASIGNAR_CITA_A_SOLICITUD` después de `ASIGNAR_CITA`. Se descarta porque son dos peticiones y es más fácil que una se ejecute y la otra no.

### Justificación

Sin este campo, `ISolicitudService.asignarCita(idSolicitud, idCita)` no se puede invocar desde CU13, porque el protocolo de citas solo lleva los datos de la cita. Añadir el campo opcional mantiene las citas sin solicitud y cierra el enlace que exigen la DEC-067 y la DEC-087.

### Estado

✅ Aprobada

---

## DEC-089: Cancelación de la cita y liberación de la solicitud

**Fecha:** 27/11/2026

### Decisión

Se completa el ciclo de vida de la DEC-087 para cuando una cita enlazada deja de estar `PROGRAMADA` sin que se haya registrado una prueba.

- Se añade a `ISolicitudService` (DEC-083) la operación `desasignarCita(long idCita)`:
  - Si existe una solicitud `CITADA` con ese `id_cita`, la pasa a `PENDIENTE_DE_CITAR` y deja `id_cita` vacío.
  - Si no existe ninguna solicitud con esa cita, no hace nada.
  - Si existe pero no está `CITADA`, no la modifica y lo registra en el log.
- `CitaService.cancelarCita` (DEC-046), después de cancelar la cita, llama a `ISolicitudService.desasignarCita(idCita)`. Así la solicitud vuelve a estar pendiente de citar y se puede asignar otra cita.
- Si falla `desasignarCita`, la cita queda cancelada y se registra en el log. No se revierte la cancelación porque la cita ya no está `PROGRAMADA`; cuando exista una transacción compartida se hará todo o nada.
- Reprogramar una cita (DEC-045) no cambia el estado de la solicitud: sigue `CITADA` y conserva el mismo `id_cita`.
- Para CU12, la baja del paciente no libera las solicitudes: las cancela. La operación concreta queda pendiente de acordar con CU12 (por ejemplo, `cancelarSolicitudesDePaciente(dni)`), porque `buscarSolicitudes` exige `idMedico`. Deberá pasar a `CANCELADA` las solicitudes `PENDIENTE_DE_CITAR` y `CITADA` del paciente, además de cancelar sus citas `PROGRAMADA`.
- `desasignarCita` no se expone por sockets: la usan CU13 y CU15 desde el propio servidor, igual que `asignarCita`.

### Alternativas consideradas

Dejar la solicitud `CITADA` con una cita cancelada. Se descarta porque `asignarCita` solo acepta solicitudes `PENDIENTE_DE_CITAR`, así que esa solicitud ya no se podría volver a citar.

Pasar siempre la solicitud a `CANCELADA` al cancelar la cita. Se descarta porque cancelar una cita no significa cancelar la prueba solicitada: el paciente puede seguir necesitando la prueba y solo se ha anulado la cita.

### Justificación

Cierra el caso que la DEC-087 dejaba abierto y evita solicitudes bloqueadas en `CITADA` cuando su cita ya no existe. Mantiene la separación: CU13 cancela la cita y CU06 cambia el estado de la solicitud.

### Estado

✅ Aprobada

---

## DEC-090: Adaptador de CU10 y semántica de `solicitudesConCita`

**Fecha:** 27/11/2026

### Decisión

Se concreta el adaptador que sustituye a `SolicitudesDePrueba.SIN_CU06` (DEC-083) y el contrato de `solicitudesConCita`.

- `solicitudesConCita(idMedico, dni)` devuelve solo las solicitudes del médico con `estado = CITADA` y `id_cita` no nulo. `dni` vacío significa «todas». El orden no importa: CU10 vuelve a ordenar por inicio de la cita.
- `SolicitudesDePruebaAdapter` implementa `SolicitudesDePrueba` (CU10) y envuelve `ISolicitudService`:
  - `buscar(idSolicitud)` → `obtenerSolicitud(idSolicitud)`; si no existe, devuelve `Optional.empty()`.
  - `conCitaDelMedico(idMedico, dni)` → `solicitudesConCita(idMedico, dni)`, traduciendo cada `Solicitud` a `SolicitudDePrueba`.
  - `marcarRealizada(idSolicitud)` y `marcarCancelada(idSolicitud)` → las operaciones de CU06.
- Para traducir `idTipoPrueba` al nombre que espera `SolicitudDePrueba.tipoPrueba`, el adaptador recibe `ICatalogoPruebas` (DEC-082) y usa `obtenerTipoPrueba(id).nombre()`. La prioridad se envía como `prioridad().name()`.
- El adaptador vive en CU10 (`es.uclm.esi.iso2.servidor.pruebas`) porque implementa la interfaz provisional de CU10. CU06 solo expone `ISolicitudService` y `Solicitud`; no depende de CU10.
- En `Servidor.crear` se crea `SolicitudService`, un `CatalogoPruebas` y el adaptador, y se pasa el adaptador a `PruebaService` en lugar de `SIN_CU06`. `SIN_CU06` puede quedarse para pruebas aisladas de CU10, pero el servidor real no debe usarlo.
- El `CatalogoPruebas` que implementa `ICatalogoPruebas` debe ser una clase independiente de `CitaService`, para no crear un ciclo: `SolicitudService` necesita el catálogo y `CitaService` necesita `ISolicitudService` (DEC-088). Puede envolver el mismo `CitaDAO` o un DAO propio.

### Alternativas consideradas

Que CU06 implemente `SolicitudesDePrueba`. Se descarta porque obligaría a CU06 a depender de la interfaz provisional de CU10 y a mantener dos contratos.

Que el adaptador consulte el nombre del tipo por sockets. Se descarta porque el adaptador está en el servidor y puede usar `ICatalogoPruebas` directamente.

### Justificación

Deja cerrado el contrato que hoy no funciona con `SIN_CU06` y evita que CU10 y CU06 dupliquen consultas o dependan de la representación interna del otro.

### Estado

✅ Aprobada

---

## DEC-091: Estructura del servidor y servicio de pacientes para otros casos de uso

**Fecha:** 26/11/2026

### Decisión

- El servidor se organiza en paquetes de `es.uclm.esi.iso2.servidor`: `pacientes` (CU12), `persistencia` (acceso a la base de datos) y `red` (sockets y protocolo). Cada caso de uso añade su propio paquete, como `citas` en CU13 (DEC-063).
- Las reglas de CU12 están en `PacienteService`, y el resto del servidor solo depende de la interfaz **`IPacienteService`** (`alta`, `buscar`, `modificar`, `baja` y `comprobar`). Con esto se cierra el punto pendiente de la DEC-064: `CitaService` debe recibir un `IPacienteService` y usar `comprobar(dni)`.
- Los errores de negocio se lanzan como `PacienteException`, con el código y el campo del protocolo (DEC-057).
- Al dar de baja a un paciente, `PacienteService` llama a un objeto `CancelacionCitas` con el motivo «Baja del paciente» (DEC-048). Mientras no exista CU13 se usa `CancelacionCitas.NINGUNA`, que no hace nada. Cuando exista, en `Servidor.crear` se pasará `citaService::cancelarCitasPendientes` (DEC-063). Primero se cancelan las citas y después se da de baja al paciente, de modo que si falla la cancelación el paciente sigue activo y se puede repetir la baja.
- Las operaciones del protocolo se registran en `ManejadorPeticiones` con `registrar(nombre, operacion)`. CU12 registra las suyas en `OperacionesPacientes`, y cada caso de uso hará lo mismo con las suyas, sin modificar las de los demás. Una petición desconocida o con un número de campos incorrecto recibe `PETICION_NO_VALIDA`, y un fallo inesperado recibe `ERROR_INTERNO` sin cerrar la conexión.
- `ServidorSockets` atiende cada cliente en un hilo propio (DEC-039) y responde una línea por cada línea recibida, hasta que el cliente cierra la conexión.

### Justificación

Permite que CU13 y los demás casos de uso usen los pacientes y añadan sus operaciones sin tocar el código de CU12, y deja preparada la cancelación de citas de la DEC-048 antes de que exista CU13.

### Estado

✅ Aprobada

---

## DEC-092: Acceso a MySQL, script SQL y configuración del servidor

**Fecha:** 26/11/2026

### Decisión

- El acceso a datos se hace con **JDBC** (`mysql-connector-j` 9.7.0), sin ORM. Cada clase DAO (en CU12, `PacienteDAO`) abre una conexión por operación con `FabricaConexiones` y la cierra al terminar, de modo que los hilos de distintos clientes no comparten conexiones.
- El script de la DEC-031 está en `servidor/src/main/resources/sql/`:
  - `00_usuario.sql`: crea la base de datos `radiodiagnostico` y el usuario `radiodiagnostico`. Se ejecuta una vez como administrador de MySQL.
  - `01_esquema.sql`: las tablas. Cada caso de uso añade las suyas en una sección propia. Se puede ejecutar varias veces sin borrar datos.
  - `02_datos.sql`: datos de ejemplo (los mismos pacientes que el modo sin servidor del cliente). Usa `INSERT IGNORE` para poder repetirlo.
- La unicidad del DNI (clave primaria) y de la tarjeta sanitaria (restricción `uk_paciente_tarjeta`) la garantiza también la base de datos. Así, dos altas simultáneas con el mismo DNI no pueden crear dos pacientes: la segunda recibe `DNI_DUPLICADO`.
- Los campos opcionales vacíos se guardan como `NULL`.
- La configuración por defecto (puerto 5050, URL, usuario y contraseña de desarrollo) está en `servidor/src/main/resources/servidor.properties`. Cada valor se puede sustituir con una propiedad del sistema (`-Dradiodiagnostico.bd.contrasena=...`) o con una variable de entorno (`RADIODIAGNOSTICO_BD_CONTRASENA`). La contraseña del repositorio es solo para desarrollo.
- El servidor se arranca con `mvn exec:java` desde la carpeta `servidor`.

### Alternativas consideradas

Usar un ORM como Hibernate. Se descarta porque añade dependencias y configuración que no aportan nada con tablas tan sencillas.

### Justificación

Es la forma más sencilla de cumplir la DEC-030 (MySQL) y la DEC-031 (script en el repositorio), y deja claro qué SQL se ejecuta en cada operación.

### Estado

✅ Aprobada

---

## DEC-093: Pruebas del servidor con H2 en memoria

**Fecha:** 26/11/2026

### Decisión

Las pruebas del servidor usan **H2** en memoria en modo MySQL (`jdbc:h2:mem:...;MODE=MySQL;DATABASE_TO_LOWER=TRUE`), solo como dependencia de test. Crean las tablas ejecutando el mismo `01_esquema.sql` que se usa en MySQL, con la clase `ScriptSql`. Por eso los scripts solo usan SQL compatible con los dos.

### Alternativas consideradas

- Probar contra MySQL real, en local y con un servicio MySQL en GitHub Actions. Se descarta porque cada integrante necesitaría MySQL para pasar `mvn verify`.
- Excluir las clases DAO de la cobertura y probarlas a mano. Se descarta porque el acceso a datos es una de las partes con más riesgo.

### Justificación

Las pruebas no necesitan instalar ni configurar nada, la CI funciona sin cambios y se prueba el SQL real del proyecto.

### Estado

✅ Aprobada

---

## DEC-094: Diagramas de análisis por caso de uso (BCE y secuencia)

**Fecha:** 30/11/2026

### Decisión

Cada caso de uso lleva en su fase de análisis:

- Un **diagrama de clases de análisis** con estereotipos de frontera (*boundary*), control (*control*) y entidad (*entity*), que marca como colaboradoras las clases de otros casos de uso.
- Un **diagrama de secuencia de análisis** por cada flujo relevante (principal y alternativos con comportamiento propio), escritos en PlantUML y guardados en `docs/diagramas/<CUxx>/`.

Las entidades de análisis deben corresponder a clases del módulo `comun` o a las de otro caso de uso; el análisis no crea entidades que otro caso de uso ya tenga. Esta decisión sustituye a la DEC-051 (sin diagramas individuales de análisis) por una indicación posterior de la profesora. La DEC-051 pasará a «Sustituida por la DEC-094» cuando esta se apruebe.

Para los casos de uso ya diseñados, los diagramas se añaden sin cambiar el diseño: son una vista de análisis previa a él. CU09 se entrega primero.

### Alternativas consideradas

Mantener solo los diagramas generales (DEC-051). Se descarta porque la profesora ha pedido el análisis con BCE y secuencia.

### Justificación

Hace visible el reparto de responsabilidades entre frontera, control y entidad antes del diseño y permite revisar que cada caso de uso reutiliza las entidades existentes en lugar de crear otras.

### Estado

✅ Aprobada

---

## DEC-095: Ejecución secuencial por bloques de iteración y control de Pull Requests

**Fecha:** 01/12/2026

### Decisión

El desarrollo e integración del código se ejecutará estrictamente por bloques de iteración en orden secuencial. No se abrirán ni integrarán *Pull Requests* pertenecientes a bloques posteriores mientras permanezcan abiertas incidencias o PR del bloque en curso. Asimismo, se documenta que el desfase respecto a las fechas iniciales del PUD responde al tiempo de adaptación inicial de la arquitectura y al ajuste en el reparto individual de casos de uso (DEC-049).

### Justificación

Evita que modificaciones concurrentes sobre clases compartidas invaliden las pruebas de *Pull Requests* pendientes de revisión y asegura que cada incremento funcional se cierre de forma estable antes de pasar al siguiente.

### Estado

✅ Aprobada

---

## DEC-096: Reparto cruzado por parejas para pruebas del Bloque 1 y uso de skill común

**Fecha:** 01/12/2026

### Decisión

Para el primer bloque de iteraciones, las pruebas unitarias se realizarán de forma cruzada mediante las siguientes parejas:

- **Héctor Espinosa Navarro ↔ Álvaro Braojos Martín**
- **Alberto Calvo de Mora Riballo ↔ Pablo Pardo Sánchez**
- **Carla Dacuña Fernández ↔ Óscar Carrasco Ramírez**

Para el diseño de los casos de prueba se empleará una *skill* común de asistencia por IA que genera previamente los valores de entrada y escenarios de equivalencia para su validación antes de implementar los tests.

### Justificación

Garantiza que ningún integrante pruebe su propio código, mejora la cobertura y detección de fallos y estandariza la estructura de las pruebas en todo el proyecto.

### Estado

✅ Aprobada

---

## DEC-097: Publicación de la primera *release* y gestión del versionado

**Fecha:** 01/12/2026

### Decisión

Una vez completadas las implementaciones y pruebas cruzadas del Bloque 1, se integrará el resultado en `main` mediante la creación de la primera *release* oficial, retirando el sufijo `-SNAPSHOT` del proyecto Maven e incrementando el número de versión conforme se añadan nuevos bloques funcionales.

### Justificación

Cumple con los criterios de gestión de configuración y entregas incrementales establecidos en la asignatura, asegurando que la rama `main` contenga siempre una versión estable y verificada.

### Estado

✅ Aprobada

---
## DEC-098: Guía de versionado

**Fecha:** 07/12/2026 · **Modificada:** 12/12/2026

### Decisión

Se adopta la guía `docs/guias/Guia_rapida_versionado.md` (versión 2.1). Los números de versión tienen la forma `X.Y.Z` (Semantic Versioning) y, según ha indicado la profesora, **la versión 1.0.0 es la que se entrega al final del proyecto**. Hay dos números distintos:

- **Pom padre** (producto): `<version>` del `pom.xml` raíz y `<version>` dentro de `<parent>` en `comun`, `servidor` y `cliente`. Sube **+0.1.0 en cada *release***, en la rama `release/*`, y es el número del tag. Tras publicarla, el padre de `develop` pasa a la siguiente versión con `-SNAPSHOT`, en una rama `chore/*`.
- **Módulos**: `<version>` de `comun`, `servidor` y `cliente`, y la dependencia de `comun` en el `<dependencyManagement>` del pom raíz. Cada uno sube **+0.1.0 al cerrar una iteración que lo modifica**, en el PR de cierre (`build/cierre-CUxx`). Un módulo que la iteración no toca conserva su número.
- **X** vale 0 durante todo el desarrollo. En la entrega final, el padre y los tres módulos pasan a **1.0.0**.
- **Z** solo sube en una rama `release/*` o `hotfix/*`, en el padre y en el módulo afectado.
- `-SNAPSHOT` solo se usa en el padre y en los `<parent>`, y se quita en la rama `release/*`.

*Releases* previstas, según el Plan de Gestión de la Configuración: `v0.1.0` (CU12, CU13, CU06, CU10, CU09), `v0.2.0` (CU01, CU02, CU03, CU08, CU14, CU15, CU22), `v0.3.0` (CU04, CU05, CU07, CU11, CU16, CU21), `v0.4.0` (CU17, CU18) y `v1.0.0` (CU19, CU20, CU23, CU24), que es la entrega final.

### Alternativas consideradas

Mantener la versión 1.0 de la guía (X por *release* y una sola versión para todo el proyecto). Se descarta porque la primera *release* ya sería la 1.0.0 y la entrega final la 5.0.0, cuando la 1.0.0 debe ser la entrega final.

Subir también el padre en cada iteración. Se descarta porque el producto solo cambia cuando se publica, y las iteraciones ya quedan reflejadas en las versiones de los módulos.

### Justificación

Hace que la 1.0.0 coincida con la entrega final, como pide la profesora. Separar los dos números cumple la indicación del seguimiento del 29/11: cada iteración debe subir la versión de los módulos que modifica. Así, el padre indica las *releases* publicadas y cada módulo, las iteraciones que lo han cambiado.

### Consecuencias

- `main` y `develop` tenían el padre en 1.0.0 y los módulos en 1.4.0. Se corrigieron (PR #129, #130 y #131) a:
  - `main`: padre 0.1.0 y módulos 0.5.0 (Bloque 1).
  - `develop`: padre 0.1.0 y módulos 0.7.0 (Bloque 1, CU01 y CU02).
  Todos esos casos de uso modificaron los tres módulos.
- El tag y la *release* `v1.0.0` se sustituyeron por `v0.1.0` sobre `main`.
- Los títulos de las issues de los casos de uso llevan la versión de módulo de su iteración: CU12 0.1.0, CU13 0.2.0, CU06 0.3.0, CU10 0.4.0, CU09 0.5.0, CU01 0.6.0 y CU02 0.7.0. Los siguientes, según el orden en que se cierren.
- La plantilla de PR, el Plan de Gestión de la Configuración y la guía diaria se actualizan con este esquema.

### Estado

✅ Aprobada

---

## DEC-099: Identificación provisional del paciente por DNI en CU03

**Fecha:** 07/12/2026

### Decisión

Mientras no exista CU23 (autenticación), el paciente que consulta su historial se identifica con su DNI/NIE. El cliente lo toma de la propiedad `-Dradiodiagnostico.paciente` o de un campo de la pantalla, y lo envía como primer campo de cada petición de CU03. El servidor valida el formato (mismas reglas que CU12) y comprueba con `IPacienteService::comprobar` que el paciente existe y está activo, igual que CU13 (DEC-064). Cuando exista CU23, el DNI saldrá de la sesión y el campo de la pantalla desaparecerá; el protocolo no cambia.

### Alternativas consideradas

Esperar a CU23 para hacer CU03. Se descarta porque CU23 está planificado más tarde y bloquearía la iteración.

### Justificación

Es la misma solución provisional que usan CU06, CU10 y CU09 con el identificador del médico (DEC-072) y que propone CU01 para el paciente.

### Estado

✅ Aprobada

---

## DEC-100: Consulta de solo lectura propia para el historial (CU03)

**Fecha:** 07/12/2026

### Decisión

CU03 tiene su propio servicio (`IHistorialService` / `HistorialService`) y su propio DAO (`HistorialDAO`) en el paquete `servidor.historial`. El DAO hace una única consulta `SELECT` que une `prueba` (CU10), `solicitud` y `tipo_prueba` (CU06) e `informe` (CU09) filtrando por el DNI del paciente. No escribe en ninguna tabla ni cambia el código de CU06, CU09 ni CU10. Del resto del servidor solo usa `ComprobacionPaciente` (CU13/CU12).

### Alternativas consideradas

Ampliar `IConsultaPruebas` (CU10) con una búsqueda por paciente y crear una interfaz de consulta de informes en CU09. Se descarta en esta iteración porque obliga a cambiar código de otros compañeros mientras sus casos de uso siguen abiertos (DEC-095), y haría una consulta por prueba en lugar de una sola.

### Justificación

Las búsquedas de CU10 y CU09 van siempre por médico, y CU03 necesita buscar por paciente. Una consulta de solo lectura no puede romper las reglas de los otros casos de uso. A cambio, si cambian esas tablas, hay que revisar `HistorialDAO`.

### Estado

✅ Aprobada

---

## DEC-101: Operaciones del protocolo de sockets para CU03

**Fecha:** 07/12/2026

### Decisión

Se añaden dos operaciones en `ProtocoloHistorial` (módulo `comun`), con el formato y escape de DEC-057:

- `CONSULTAR_HISTORIAL;dni;desde;hasta` → `OK;n;<prueba>…`. Fechas `aaaa-mm-dd`, opcionales.
- `OBTENER_PRUEBA_HISTORIAL;dni;idPrueba` → `OK;<detalle>`.
- `<prueba>` = `idPrueba;tipoPrueba;fechaHoraRealizacion;idMedico;informeDisponible` (5 campos).
- `<detalle>` = los 5 de `<prueba>` + `observaciones;hallazgos;conclusion;fechaInforme` (9 campos).

No se crean códigos de error nuevos: se reutilizan `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO` (con el campo), `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA` (CU12) y `PRUEBA_NO_ENCONTRADA` (CU09).

### Justificación

Mantiene la forma del resto de protocolos y evita tocar `CodigoError`, que comparten todos.

### Estado

✅ Aprobada

---

## DEC-102: Qué ve el paciente en su historial

**Fecha:** 07/12/2026

### Decisión

- Solo pruebas `REALIZADA`; las `CANCELADA` no forman parte del historial.
- El informe solo se muestra si está `FINALIZADO`; un `BORRADOR` cuenta como «Pendiente».
- No se muestran las incidencias internas de CU10 ni las imágenes de CU09 en esta iteración.
- Una prueba de otro paciente, cancelada o inexistente responde siempre `PRUEBA_NO_ENCONTRADA`, para no revelar que existe.
- El paciente dado de baja no puede consultar su historial (`PACIENTE_DE_BAJA`).

### Justificación

RF03 habla de pruebas «realizadas». Un borrador puede cambiar y no debe llegar al paciente. Mostrar pruebas ajenas, aunque sea su existencia, sería un problema de privacidad de datos de salud.

### Estado

✅ Aprobada

---
## DEC-103: Modelo de la notificación

**Fecha:** 07/12/2026

### Decisión

Se concretan los datos del apartado 8 de la especificación de CU02. `Notificacion`, `TipoNotificacion` y `EstadoNotificacion` van en el módulo `comun` (DEC-058), paquete `es.uclm.esi.iso2.comun.dominio`. `Notificacion` es un `record` inmutable, como `Cita` e `Informe`.

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| Identificador | `long` | Automático | Lo asigna la base de datos. |
| DNI del paciente | `String` | Sí | Paciente activo de CU12 al crearla (RN-01). |
| Tipo | `TipoNotificacion` | Sí | `INFORME_DISPONIBLE`, `RECORDATORIO_CITA` o `PREPARACION_PRUEBA` (RN-02). |
| Origen | `long` | Sí | Identificador del informe (CU09) o de la cita (CU13). |
| Asunto | `String` | Sí | Entre 1 y 100 caracteres. |
| Mensaje | `String` | Sí | Entre 1 y 500 caracteres; sin datos clínicos del informe (RN-08). |
| Estado | `EstadoNotificacion` | Sí | `PENDIENTE`, `ENVIADA` o `LEIDA`. |
| Intentos de envío | `int` | Automático | Empieza en 0; máximo 3 (DEC-105). |
| Fecha de creación | `LocalDateTime` | Automático | La asigna el servidor. |
| Fecha de envío | `LocalDateTime` | Al enviar | Vacía mientras es `PENDIENTE`. |
| Fecha de lectura | `LocalDateTime` | Al leer | Vacía mientras no se abre. |

- Una notificación se identifica de forma única por su **tipo y su origen** (RN-03): no se envían dos avisos del mismo tipo para el mismo informe o la misma cita.
- Los textos los genera el servidor con plantillas fijas (`PlantillasNotificacion`); el usuario no escribe ninguno, así que no hay validador de entrada. Si el texto de preparación de un tipo de prueba supera los 500 caracteres del mensaje, se corta.
- No se crea ninguna otra entidad: las citas, los tipos de prueba, los pacientes y los informes son los de CU13, CU06, CU12 y CU09.

### Alternativas consideradas

Una clase de notificación por tipo (herencia). Se descarta porque los tres tipos tienen exactamente los mismos datos y solo cambia el texto; bastaría complicar el código sin aportar nada.

Guardar los avisos solo en el registro, sin tabla. Se descarta porque el paciente tiene que poder consultarlos (CA-07) y porque hay que evitar duplicados y reintentar los pendientes.

### Justificación

El apartado 8 de la especificación dejaba los límites entre corchetes y sin ellos no se pueden programar los textos ni diseñar los casos de prueba (valores límite).

### Estado

✅ Aprobada

---

## DEC-104: Interfaces del servicio de notificaciones y de sus colaboradores

**Fecha:** 07/12/2026

### Decisión

Las reglas de negocio de CU02 están en `NotificacionService` (módulo `servidor`, paquete `es.uclm.esi.iso2.servidor.notificaciones`). Implementa **dos** interfaces con funciones distintas (principio de segregación de interfaces):

| Interfaz | Quién la usa | Operaciones |
|---|---|---|
| `INotificador` (ya existe, de CU09, DEC-069) | `InformeService` | `avisarInformeDisponible(dniPaciente, idInforme)`. **No cambia.** |
| `INotificacionService` (nueva) | `OperacionesNotificaciones` (red) y `PlanificadorAvisos` | `listarNotificaciones(dni)`, `abrirNotificacion(dni, id)` y `revisarAvisos()`. |

| Operación | Qué hace | Si falla |
|---|---|---|
| `avisarInformeDisponible(dni, idInforme)` | Comprueba el paciente (RN-01), crea la notificación `INFORME_DISPONIBLE` si no existe (RN-03) y la envía. | Si el paciente no es válido, lanza `NotificacionException`. Si falla el envío, la deja `PENDIENTE` y no lanza nada (RN-06). |
| `listarNotificaciones(dni)` | Notificaciones del paciente, de más reciente a más antigua. | — (vacía si no tiene). |
| `abrirNotificacion(dni, id)` | Devuelve la notificación y, si no lo estaba, la pasa a `LEIDA` con su fecha (RN-07). | `NOTIFICACION_NO_ENCONTRADA` si no existe o es de otro paciente. |
| `revisarAvisos()` | Genera los avisos de las citas próximas (RN-04 y RN-05), envía los nuevos y reintenta los pendientes. Devuelve cuántos ha enviado. | No lanza: cada fallo de envío se registra. |

`NotificacionService` recibe en su constructor las interfaces de las que depende:

- `ICitaService` (CU13, sin cambios): usa `buscarCitas(null, desde, hasta, PROGRAMADA)` para las citas próximas y `obtenerCita(id)` para comprobar que un aviso pendiente sigue vigente. No se añade ningún método a CU13.
- `ICatalogoPruebas` (CU06, sin cambios): `obtenerTipoPrueba(id)` da el nombre y la preparación del tipo de prueba. No se usa `ICitaService.listarTiposPrueba()` porque devuelve el tipo sin la preparación.
- `ComprobacionPaciente` (CU12, sin cambios): comprueba que el paciente existe y está activo.
- `ICanalNotificacion` (nueva, un método `enviar(Notificacion)`): es el Servicio de Notificaciones, actor secundario. `CanalNotificacionSimulado` solo escribe en el registro, igual que `NotificadorSimulado` (DEC-069), hasta que CU20 aporte un servicio real.
- `NotificacionDAO` (nuevo, JDBC) y `Clock` (para fijar la hora en las pruebas, como `CitaService`).

`Servidor.crear` es el único sitio que ensambla las piezas. Sustituye `NotificadorSimulado` por `NotificacionService` al crear `InformeService`: es la línea que la DEC-069 dejó prevista. `InformeService` no cambia.

Los errores se lanzan como `NotificacionException` con un código de la DEC-106.

### Alternativas consideradas

Una sola interfaz con las cuatro operaciones. Se descarta porque obligaría a `InformeService` a depender de operaciones que no usa, y porque `INotificador` ya existe y CU09 lo usa.

Añadir a `ICitaService` un método «citas próximas». Se descarta porque obligaría a modificar CU13, que ya está integrado y probado; `buscarCitas` con `dni = null` ya devuelve lo necesario.

Que `NotificacionService` consulte `IInformeService` para comprobar que el informe existe. Se descarta porque crearía un ciclo (`InformeService` → `INotificador` → `NotificacionService` → `IInformeService`).

### Justificación

Mantiene CU09 intacto, no toca CU13 ni CU12 y permite probar `NotificacionService` con un canal y un reloj simulados, sin servidor ni base de datos real.

### Estado

✅ Aprobada

---

## DEC-105: Generación automática de avisos, preparación y reintentos

**Fecha:** 07/12/2026

### Decisión

Los avisos de citas se generan por **revisión periódica**: `PlanificadorAvisos` (un `ScheduledExecutorService` de un solo hilo) llama a `INotificacionService.revisarAvisos()` **cada hora** y al arrancar el servidor. Se arranca en `Servidor.arrancar()` y se detiene en `Servidor.close()`. El periodo se puede cambiar para las pruebas.

Concreta los valores entre corchetes de la especificación:

| Regla | Valor |
|---|---|
| RN-04 Recordatorio de cita | Citas `PROGRAMADA` con inicio posterior a ahora y hasta **24 horas** después (límite superior incluido). |
| RN-05 Preparación de la prueba | Citas `PROGRAMADA` con inicio posterior a ahora y hasta **48 horas** después, cuyo tipo de prueba tenga preparación notificable. |
| RN-06 Reintentos | Hasta **3 intentos** de envío por notificación. Al tercero fallido queda `PENDIENTE` y no se reintenta más; se registra. |

**Preparación notificable.** Los datos de ejemplo del catálogo (CU06) guardan `No requiere preparación` en el tipo «Radiografía de tórax». Por eso «tiene instrucciones» significa que el texto, sin espacios, **no está vacío y no es igual, sin distinguir mayúsculas, a `No requiere preparación`**. Esa constante vive en `PlantillasNotificacion`.

**Cómo se evitan los duplicados.** La restricción `UNIQUE (tipo, id_origen)` de la tabla impide guardar dos veces el mismo aviso, aunque dos revisiones coincidan. Si la notificación ya existe, se salta; si estaba `PENDIENTE`, se reintenta.

**Citas canceladas o realizadas.** No se buscan (solo `PROGRAMADA`) y, si una cita se cancela antes de enviar un aviso pendiente, no se envía (FA-05).

### Alternativas consideradas

Generar el recordatorio al crear la cita, con una acción programada para 24 horas antes. Se descarta porque obligaría a CU13 a conocer CU02 y porque las citas reprogramadas o canceladas dejarían avisos inválidos.

Un `ScheduledExecutorService` por tipo de aviso. Se descarta porque los tres tipos salen de la misma consulta de citas.

Una librería de planificación (Quartz). Se descarta porque no hace falta una dependencia nueva para una tarea cada hora.

### Justificación

La descripción del PUD pide «generación automática de recordatorios» y no depender de CU13 evita que un cambio en las citas afecte a los avisos (riesgo indicado en el plan). La revisión cada hora es suficiente para ventanas de 24 y 48 horas.

### Estado

✅ Aprobada

---

## DEC-106: Operaciones del protocolo, errores y tabla de notificaciones

**Fecha:** 07/12/2026

### Decisión

Se añaden dos operaciones a los sockets (DEC-039). Se usa el mismo formato y escape que `Protocolo` (DEC-057) y las fechas de `ProtocoloCitas` (`aaaa-mm-ddThh:mm`). Las define `ProtocoloNotificaciones` (`comun`) y las atiende `OperacionesNotificaciones` (`servidor.red`), que se registra en `ManejadorPeticiones` como las demás.

`<notificación>` son 11 campos: `id;dni;tipo;idOrigen;asunto;mensaje;estado;intentos;fechaCreacion;fechaEnvio;fechaLectura`. Un campo vacío es «no indicado».

| Petición | Respuesta correcta | Errores |
|---|---|---|
| `LISTAR_NOTIFICACIONES;dni` | `OK` y las notificaciones del paciente (11 campos cada una), de más reciente a más antigua. Sin ninguna: `OK`. | `CAMPO_OBLIGATORIO;dni` |
| `ABRIR_NOTIFICACION;dni;id` | `OK;<notificación>` ya en `LEIDA`. | `CAMPO_OBLIGATORIO;dni`, `CAMPO_NO_VALIDO;id`, `NOTIFICACION_NO_ENCONTRADA` |

- Se añade **un** código a `CodigoError`: `NOTIFICACION_NO_ENCONTRADA`. Cubre «no existe» y «es de otro paciente» con el mismo código, para no revelar que existe (FA-08, RN-07). El resto de errores reutiliza los que ya hay.
- Un número de argumentos incorrecto lo responde `ManejadorPeticiones` con `PETICION_NO_VALIDA`. El envío de avisos no es una operación del protocolo: lo hacen `CU09` y el planificador dentro del servidor.

**Tabla `notificacion`** (se añade a `01_esquema.sql`, DEC-031):

| Columna | Tipo | Observaciones |
|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | Clave primaria. |
| `dni_paciente` | `CHAR(9)` | Sin clave ajena, como `cita` y `solicitud`: el servidor comprueba el paciente antes. Índice con `fecha_creacion`. |
| `tipo` | `VARCHAR(20)` | `CHECK` con los tres tipos. |
| `id_origen` | `BIGINT` | Informe o cita. |
| `asunto`, `mensaje` | `VARCHAR(100)`, `VARCHAR(500)` | — |
| `estado` | `VARCHAR(10)` | `CHECK` en `PENDIENTE`, `ENVIADA`, `LEIDA`; por defecto `PENDIENTE`. |
| `intentos` | `INT` | Por defecto 0. |
| `fecha_creacion`, `fecha_envio`, `fecha_lectura` | `DATETIME` | Las dos últimas admiten `NULL`. |

Restricción `UNIQUE (tipo, id_origen)` (RN-03). Las pruebas del servidor usan H2 con el mismo esquema (DEC-093).

### Alternativas consideradas

Una operación `ENVIAR_NOTIFICACION` en el protocolo. Se descarta porque el envío lo origina el propio servidor (CU09 y el planificador) y exponerlo permitiría que un cliente genere avisos falsos.

Un código de error distinto para «de otro paciente». Se descarta porque permitiría a un paciente saber qué identificadores existen.

### Justificación

Solo se añade lo que la consulta del paciente necesita (CA-07), con el mismo patrón que `ProtocoloCitas` y `ProtocoloInformes`, y el `UNIQUE` hace la prevención de duplicados atómica sin código extra.

### Estado

✅ Aprobada

---

## DEC-107: Estructura del cliente de CU02 y paciente provisional

**Fecha:** 07/12/2026

### Decisión

El cliente de CU02 sigue la misma estructura en capas que CU12, CU13 y CU09 (DEC-059 y DEC-073):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaNotificaciones` (+ FXML) y `TareaNotificaciones` (ejecuta las peticiones fuera del hilo de JavaFX). Sin lógica. |
| Lógica (`logica`) | `GestorNotificacionesCliente`, `ResultadoNotificaciones<T>`, `MensajesNotificaciones` (texto de cada código de error) y `FormatosNotificaciones` (texto del tipo y del estado; las fechas las formatea `FormatosCitas`). |
| Servicio de red (`servicio`) | `ServicioNotificaciones` (interfaz), `ServicioNotificacionesSocket`, `ServicioNotificacionesEnMemoria`, `FabricaServicioNotificaciones` y `ExcepcionNotificaciones`. |

- `FabricaServicioNotificaciones` lee las mismas propiedades que `FabricaServicio` (`radiodiagnostico.modo`, `.host`, `.puerto`) y añade `radiodiagnostico.paciente`, el DNI **provisional** del paciente (RN-09), con valor por defecto `12345678Z` (el de los datos de ejemplo). Lo sustituirá CU23. Es la misma propiedad y el mismo criterio provisional que usa CU03 en la DEC-099, de modo que un cliente con el rol `paciente` identifica al paciente igual para consultar el historial (CU03) y las notificaciones (CU02).
- `AplicacionCliente` añade el rol de lanzamiento `paciente` (pestaña «Notificaciones (CU02)») y la pantalla `notificaciones`, igual que CU09 añadió `informes`. Los roles `administrativo` y `medico` no cambian.
- La pantalla solo llama a `GestorNotificacionesCliente`, que es lo único que se prueba con JUnit (DEC-060).

### Alternativas consideradas

Reutilizar `ResultadoInformes<T>` y `TareaInformes` de CU09 para no crear más clases. Se descarta porque los nombres y los mensajes son de otro caso de uso y acoplaría CU02 a CU09. Queda anotado que `Resultado`, `ResultadoCitas`, `ResultadoInformes` y similares se podrían unificar en una clase genérica en una refactorización posterior, fuera de esta iteración.

Que el paciente teclee su DNI en la pantalla. Se descarta porque una pantalla de paciente identificado no debe pedirlo; mientras no exista CU23 se configura por propiedad, como el médico de CU09 (DEC-072).

### Justificación

Mantiene la coherencia con los otros casos de uso y no crea nada que CU02 no necesite: el cliente solo lista y abre notificaciones.

### Estado

✅ Aprobada

---

## DEC-108: Consulta de las agendas de realización aplazada a CU14

**Fecha:** 07/12/2026

### Decisión

RF08 pide que el médico pueda consultar «las agendas de realización disponibles», pero las agendas las crea CU14 (iteración 10), que se desarrolla después de CU08 (iteración 9).

- La consulta de las agendas de realización disponibles queda fuera del alcance de CU08 en esta iteración y se incorporará cuando exista CU14 (RN-07 de la especificación de CU08).
- Mientras tanto, CU08 solo muestra la cita de cada solicitud `CITADA` (fecha, hora y recurso), que ya existe gracias a CU13.
- CU08 no implementa ninguna agenda provisional: la regla horaria de la DEC-044 la sigue usando solo CU13.

### Alternativas consideradas

Calcular huecos libres a partir del horario provisional de la DEC-044 y de las citas ya programadas. Se descarta porque sería una agenda que CU14 tendría que sustituir enseguida, y CU08 quedaría acoplado a reglas de citación que no son suyas.

Mostrar solo las citas ya programadas del tipo de prueba. Se descarta porque no responde a lo que pide RF08 (agendas *disponibles*) y daría una información engañosa.

### Justificación

Respeta el orden secuencial de las iteraciones (DEC-095): CU08 no puede depender de un caso de uso posterior. Evita escribir código provisional que se tiraría en la iteración 10.

### Consecuencias

- El criterio de aceptación de las agendas se retira de las issues #114, #115 y #116.
- El responsable de CU14 deberá añadir la consulta de agendas para el médico, reutilizando la pantalla de solicitudes de CU08 si le resulta útil.

### Estado

✅ Aprobada

---

## DEC-109: Cancelación de una solicitud desde CU08

**Fecha:** 07/12/2026

### Decisión

Según el enunciado, el médico gestiona el estado de sus solicitudes; asignar, reprogramar y cancelar citas, y gestionar las prioridades y las listas de espera, corresponde al personal administrativo. Por eso la única transición de estado que hace CU08 es la cancelación (DEC-087):

- El médico puede cancelar una solicitud suya en estado `PENDIENTE_DE_CITAR` o `CITADA`. `REALIZADA` y `CANCELADA` son estados finales y se rechazan con `SOLICITUD_NO_MODIFICABLE` (DEC-084).
- Si la solicitud está `CITADA`, primero se cancela su cita `PROGRAMADA` con el motivo «Solicitud cancelada por el médico» y después la solicitud pasa a `CANCELADA`. La cita no se elimina (DEC-046). La operación concreta de `ICitaService` que se usa se fija en el diseño de CU08.
- Si no se puede cancelar la cita, la solicitud no se cancela y se informa del error.
- La cancelación de la solicitud no guarda motivo (DEC-087): el motivo solo queda en la cita, si la había.
- Una solicitud de otro médico se trata como inexistente (`SOLICITUD_NO_ENCONTRADA`), igual que los informes de CU09 y las notificaciones de CU02. Así no se revela que existe.
- CU08 no modifica los datos de la solicitud (RN-09 de CU06).
- `ISolicitudService.marcarCancelada` (DEC-083) pasa a usarla también CU08.
- La operación de sockets para cancelar se define en el diseño de CU08, con el mismo formato que la DEC-084.

### Alternativas consideradas

Cancelar solo la solicitud y dejar la cita como está. Se descarta porque dejaría una cita `PROGRAMADA` de una prueba que ya no se va a hacer, ocupando un hueco del recurso.

Permitir cancelar solo solicitudes `PENDIENTE_DE_CITAR`. Se descarta porque obligaría al médico a pedir al personal administrativo que cancele antes la cita.

Añadir un motivo obligatorio a la solicitud. Se descarta porque la especificación no lo pide y obligaría a cambiar el modelo y la tabla de CU06 (DEC-081 y DEC-085).

Permitir al médico cambiar la prioridad o los datos de una solicitud pendiente. Se descarta porque la gestión de prioridades es del personal administrativo (CU15) y CU06 no permite modificar una solicitud registrada.

### Justificación

Mantiene coherentes la solicitud y su cita, y se limita a lo que el enunciado atribuye al médico. Reutiliza las operaciones ya definidas en `ISolicitudService` sin modificar el código de CU06.

### Estado

✅ Aprobada

---

## DEC-110: Qué es una operación en curso, su ciclo de vida y su caducidad

**Fecha:** 08/12/2026

### Decisión

CU22 «Guardar estado de operaciones en curso» (RF22) guarda lo que el personal administrativo lleva escrito de una operación compleja para que pueda continuarla después, aunque cierre la aplicación o se pierda la conexión.

- Una **operación en curso** es el conjunto de datos de una operación que todavía no se ha ejecutado. Guardarla **no ejecuta nada**: no da de alta al paciente ni crea citas. Eso ocurre solo al confirmarla (DEC-113).
- Estados (`EstadoOperacion`):

| Estado | Significado | Transiciones |
|---|---|---|
| `EN_CURSO` | Guardada y pendiente de confirmar. Es el único estado en el que se puede cambiar, confirmar o descartar. | → `CONFIRMADA`, → `DESCARTADA` |
| `CONFIRMADA` | Se ejecutó la operación real. Guarda un texto con lo que se hizo (por ejemplo «Cita 15 programada»). | final |
| `DESCARTADA` | El usuario la descartó. | final |

- Cada vez que se guarda una operación `EN_CURSO` se renueva su fecha de caducidad: **24 horas** después de ese momento. Una operación `EN_CURSO` con la fecha de caducidad ya pasada no se puede recuperar, cambiar, confirmar ni descartar (`OPERACION_CADUCADA`) y deja de aparecer en la lista. El plazo es una constante del servicio (`OperacionEnCursoService.CADUCIDAD`).
- No se borra nada: las operaciones caducadas, confirmadas y descartadas se quedan en la tabla como registro. Una operación `CONFIRMADA` o `DESCARTADA` se puede seguir recuperando por su identificador para ver su resultado, pero no aparece en la lista.

### Alternativas consideradas

Guardar automáticamente cada cambio del formulario. Se descarta porque obliga a hacer una petición por cada tecla y a decidir qué hacer con cada versión intermedia; el usuario guarda cuando quiere.

Borrar la operación al confirmarla o al caducar. Se descarta porque se pierde el rastro de lo que se hizo y no aporta nada: la lista ya oculta lo que no está en curso.

Una caducidad más larga o sin caducidad. Se descarta porque una operación abandonada durante días probablemente ya no es válida (el paciente o la cita pueden haber cambiado) y se acumularía sin límite. 24 horas cubre un turno y el siguiente.

### Justificación

Cubre lo que pide RF22 con lo mínimo: guardar, recuperar y retirar. Un ciclo de vida con tres estados evita confirmar dos veces la misma operación.

### Estado

✅ Aprobada

---

## DEC-111: Identificación provisional del usuario y aislamiento entre usuarios

**Fecha:** 08/12/2026

### Decisión

Mientras no exista CU23 (inicio de sesión), cada petición de CU22 lleva `idUsuario` como primer campo: un texto obligatorio de hasta 20 caracteres que identifica a quien guarda la operación. Es el mismo criterio provisional que el médico de CU06 y CU10 (DEC-072) y el paciente de CU03 y CU02 (DEC-099 y DEC-107).

- El cliente lo toma de la propiedad `radiodiagnostico.usuario`, con valor por defecto `recepcion1`, el de los datos de ejemplo. Lo sustituirá CU23.
- Un usuario solo ve y toca **sus** operaciones. Una operación de otro usuario se trata como inexistente (`OPERACION_NO_ENCONTRADA`), igual que los informes de CU09 y las notificaciones de CU02: así no se revela que existe.
- El servidor no comprueba que el usuario exista, porque todavía no hay tabla de usuarios.

### Alternativas consideradas

Que cualquier usuario pueda ver las operaciones de todos para pasárselas entre turnos. Se descarta porque el enunciado habla de continuar una operación propia; compartir operaciones sería otro requisito.

Usar el rol en lugar de la persona. Se descarta porque dos personas con el mismo rol se pisarían las operaciones.

### Justificación

Permite probar el aislamiento entre usuarios ahora y sustituir solo la fuente del identificador cuando llegue CU23.

### Estado

✅ Aprobada

---

## DEC-112: Tipos de operación que se pueden guardar y cómo se confirman

**Fecha:** 08/12/2026

### Decisión

**[Supuesto: el enunciado no enumera las operaciones; se proponen estas tres porque son las operaciones complejas y de varios pasos del personal administrativo ya construidas, y hay que confirmarlas con el equipo.]**

`TipoOperacion` define los tipos y los datos de cada uno. Los datos se guardan como texto, tal como los escribe el usuario.

| Tipo | Caso de uso real | Datos que se guardan |
|---|---|---|
| `ALTA_PACIENTE` | CU12, alta de paciente | los nueve datos del paciente (`dni`, `tarjetaSanitaria`, `nombre`, `apellidos`, `fechaNacimiento`, `sexo`, `telefono`, `correo`, `direccion`) |
| `PROGRAMAR_CITA` | CU13, asignar cita | `dni`, `idTipoPrueba`, `idRecurso`, `inicio` y `duracion` |
| `REPROGRAMAR_CITAS` | CU13, reprogramar varias citas | `citas`: una cita por línea, `idCita,idRecurso,inicio,duración` (lo que se deja vacío no cambia) |

- Al confirmar, la ejecuta un **`EjecutorOperacion`** (uno por tipo): `EjecutorAltaPaciente` llama a `IPacienteService.alta`, `EjecutorProgramarCita` a `ICitaService.asignarCita` y `EjecutorReprogramarCitas` a `ICitaService.reprogramarCita`. Los ejecutores **solo usan esas interfaces**: no se cambia código de CU12 ni de CU13 (DEC-052 y DEC-063), y las reglas de negocio (solapes, horario, DNI duplicado…) las siguen aplicando ellos.
- Los errores de la operación real (`PacienteException`, `CitaException`) se convierten en `OperacionEnCursoException` con **el mismo código y el mismo detalle**, de modo que el cliente los explica con los mensajes de siempre.
- Para admitir un tipo nuevo basta con añadir su constante a `TipoOperacion`, escribir su ejecutor y registrarlo en `Servidor.crear`; la tabla y el protocolo no cambian (DEC-115 y DEC-114) y la pantalla construye el formulario a partir de `TipoOperacion.campos()`.

### Alternativas consideradas

Guardar solo formularios genéricos sin ejecutor, dejando que el cliente llame a CU12 o CU13 al confirmar. Se descarta porque el cliente tendría que repetir la lógica de cada operación y no se podría hacer «todo o nada» en el servidor.

Que CU12 y CU13 expongan operaciones de «borrador». Se descarta porque obligaría a modificar casos de uso ajenos (DEC-052).

Incluir otras operaciones (por ejemplo la cancelación de citas o la modificación de un paciente). Se descarta por ahora porque no son operaciones de varios pasos en las que se pierda trabajo; se pueden añadir después con un ejecutor.

### Justificación

Es lo más pequeño que da valor real: las dos operaciones largas de recepción (dar de alta y citar) y la única de lote que existe. Añadir un tipo no obliga a tocar la tabla, el protocolo ni la pantalla.

### Estado

✅ Aprobada

---

## DEC-113: Qué se valida al guardar y qué al confirmar

**Fecha:** 08/12/2026

### Decisión

- **Al guardar** solo se comprueba la **forma**, con `ValidadorOperacionEnCurso` (en `comun`, lo usan igual el cliente y el servidor, DEC-055): usuario obligatorio y de hasta 20 caracteres; tipo válido; datos que pertenecen al tipo; cada dato de hasta 2000 caracteres; como máximo 20 datos y 4000 caracteres en total; y al menos un dato con contenido. Los espacios al principio y al final se quitan y los datos vacíos no se guardan. **No** se comprueba el contenido: un DNI mal escrito o una fecha pasada se guardan, porque una operación en curso es por definición incompleta.
- **Al confirmar**, se ejecuta la operación real con los datos guardados y es ella la que valida y aplica sus reglas.
  - Si **falla**, se devuelve su error (mismo código y detalle), **no cambia nada** y la operación sigue `EN_CURSO` con sus datos para corregirlos.
  - Si va **bien**, la operación pasa a `CONFIRMADA` con el texto de lo que se hizo (hasta 255 caracteres).
  - Si el cambio de estado no se puede guardar porque otra petición se adelantó, se responde `OPERACION_NO_EN_CURSO`.
- **Lote de citas todo o nada.** CU13 reprograma de una en una. `EjecutorReprogramarCitas` lee primero todas las líneas (si una está mal escrita no toca ninguna cita), guarda el estado anterior de cada cita antes de cambiarla y, si una falla, **devuelve las ya cambiadas a su recurso, inicio y duración anteriores**, de la última a la primera. El error lleva la línea que falló en el detalle: `citas:2`.
- El cliente, al pulsar «Confirmar», guarda lo que hay en pantalla y lo confirma en el mismo paso, de modo que lo confirmado es siempre lo que el usuario ve.

### Alternativas consideradas

Validar el contenido al guardar. Se descarta porque impide guardar justo lo que RF22 quiere conservar: lo que todavía está a medias.

Hacer el lote en una sola transacción de base de datos. Se descarta porque obligaría a que CU13 aceptara una conexión de fuera o a duplicar su lógica (DEC-052). La compensación usa solo `ICitaService`. Queda como limitación anotada: si otra persona cambia una de esas citas justo mientras se deshace, esa cita puede no recuperar su estado anterior; es un riesgo bajo con un único personal administrativo por turno.

### Justificación

Separa lo que es de CU22 (guardar con seguridad) de lo que es de CU12 y CU13 (las reglas). Confirmar nunca deja a medias un lote ni pierde lo escrito.

### Estado

✅ Aprobada

---

## DEC-114: Operaciones del protocolo y errores de CU22

**Fecha:** 08/12/2026

### Decisión

Se añaden cinco operaciones a los sockets (DEC-039), con el mismo formato y escape que `Protocolo` (DEC-057). Las define `ProtocoloOperaciones` (`comun`) y las atiende `OperacionesEnCurso` (`servidor`). Las fechas son `aaaa-mm-ddThh:mm:ss`.

`<operación>` son 9 campos fijos más los datos: `id;idUsuario;tipo;estado;resultado;creada;actualizada;caduca;n;campo;valor…` (`n` es el número de pares `campo;valor`). `<resumen>` son 6 campos: `id;tipo;estado;descripcion;actualizada;caduca`.

| Petición | Respuesta correcta | Errores |
|---|---|---|
| `GUARDAR_OPERACION;idUsuario;id;tipo;n;campo;valor…` | `OK;<operación>`. Con `id` vacío crea una; con `id` actualiza esa. | `CAMPO_OBLIGATORIO` o `CAMPO_NO_VALIDO` (con `idUsuario`, `tipo`, `id`, `datos` o el nombre del dato), `OPERACION_NO_ENCONTRADA`, `OPERACION_CADUCADA`, `OPERACION_NO_EN_CURSO` |
| `RECUPERAR_OPERACION;idUsuario;id` | `OK;<operación>` | `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO`, `OPERACION_NO_ENCONTRADA`, `OPERACION_CADUCADA` |
| `LISTAR_OPERACIONES;idUsuario;tipo` | `OK;n;<resumen>…`, de la más reciente a la más antigua; `tipo` vacío = todos. Sin ninguna: `OK;0`. | `CAMPO_OBLIGATORIO;idUsuario`, `CAMPO_NO_VALIDO;tipo` |
| `CONFIRMAR_OPERACION;idUsuario;id` | `OK;<operación>` ya `CONFIRMADA` | los de recuperar, `OPERACION_NO_EN_CURSO` y los de la operación real (por ejemplo `DNI_DUPLICADO;dni`, `SOLAPE_RECURSO;citas:2`) |
| `DESCARTAR_OPERACION;idUsuario;id` | `OK;<operación>` ya `DESCARTADA` | los de confirmar, sin los de la operación real |

- Se añaden **tres** códigos a `CodigoError` en un bloque `// --- CU22 ---`: `OPERACION_NO_ENCONTRADA` (no existe o es de otro usuario), `OPERACION_CADUCADA` y `OPERACION_NO_EN_CURSO`. El resto reutiliza los existentes.
- El detalle de un error de un lote es `citas:línea` (línea desde 1).
- Un número de argumentos incorrecto, un número de datos que no cuadra o un dato repetido lo responde `ManejadorPeticiones` con `PETICION_NO_VALIDA`.

### Alternativas consideradas

Una operación de sockets por tipo (`GUARDAR_ALTA`, `GUARDAR_CITA`…). Se descarta porque cada tipo nuevo cambiaría el protocolo; así los datos son pares `campo;valor` y el protocolo no cambia.

### Justificación

Protocolo pequeño, que no cambia al añadir tipos, con el mismo formato que el resto y con errores que el cliente ya sabe explicar.

### Estado

✅ Aprobada

---

## DEC-115: Modelo de la operación en curso y tabla `operacion_en_curso`

**Fecha:** 08/12/2026

### Decisión

`OperacionEnCurso` (`comun`) es un `record` inmutable con `id`, `idUsuario`, `tipo`, `datos` (mapa ordenado nombre → valor, solo los no vacíos), `estado`, `resultado`, `creada`, `actualizada` y `caduca`. `ResumenOperacion` (`id`, `tipo`, `estado`, `descripcion`, `actualizada`, `caduca`) es lo que se muestra en la lista; la descripción la compone `TipoOperacion.resumir` con lo que ya hay escrito (por ejemplo «12345678Z Ana López»).

**Tabla `operacion_en_curso`** (se añade a `01_esquema.sql`, DEC-031):

| Columna | Tipo | Observaciones |
|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | Clave primaria. |
| `id_usuario` | `VARCHAR(20)` | Sin clave ajena (aún no hay usuarios, DEC-111). Índice con `estado` y `actualizada`. |
| `tipo` | `VARCHAR(30)` | `CHECK` con los tipos. |
| `datos` | `TEXT` | Los datos con el formato del protocolo (`n;campo;valor…`), con su escape. Así un tipo nuevo no cambia la tabla. |
| `estado` | `VARCHAR(10)` | `CHECK`: `EN_CURSO`, `CONFIRMADA`, `DESCARTADA`. |
| `resultado` | `VARCHAR(255)` | Vacío mientras está `EN_CURSO`. |
| `creada`, `actualizada`, `caduca` | `DATETIME` | |

- Las actualizaciones se hacen con `UPDATE … WHERE id = ? AND estado = 'EN_CURSO'`, de modo que dos peticiones simultáneas no se pisan: la que llega tarde recibe `OPERACION_NO_EN_CURSO`.

### Alternativas consideradas

Una columna por cada dato posible. Se descarta porque cada tipo nuevo exigiría cambiar la tabla y habría muchas columnas vacías.

Guardar los datos como JSON. Se descarta porque el proyecto no usa ninguna biblioteca de JSON y el formato del protocolo (DEC-057) ya está probado y escapa lo necesario.

### Justificación

Una tabla simple y estable, con lo que hace falta para listar y caducar sin leer los datos.

### Estado

✅ Aprobada

---

## DEC-116: Estructura del servidor y del cliente de CU22

**Fecha:** 08/12/2026

### Decisión

**Servidor** (paquete `operaciones`): `IOperacionEnCursoService` y `OperacionEnCursoService` (con un reloj inyectable para probar la caducidad), `IOperacionEnCursoDAO` y `OperacionEnCursoDAO` (JDBC, cada operación abre y cierra su conexión, DEC-091), `OperacionEnCursoException(codigo, detalle)`, `EjecutorOperacion` y sus tres implementaciones (DEC-112), y `red/OperacionesEnCurso`. `Servidor.crear` los conecta con los servicios de CU12 y CU13 que ya tiene.

**Cliente**, con la misma estructura en capas que CU02 y CU12 (DEC-059 y DEC-107):

| Capa | Clases |
|---|---|
| Presentación | `PantallaOperaciones` (+ FXML) y `TareaOperaciones`. Sin lógica. El formulario se construye con `TipoOperacion.campos()`; un error de confirmar deja lo escrito en pantalla. |
| Lógica | `GestorOperacionesCliente`, `ResultadoOperaciones<T>`, `MensajesOperaciones` y `FormatosOperaciones`. |
| Servicio de red | `ServicioOperaciones`, `ServicioOperacionesSocket`, `ServicioOperacionesEnMemoria`, `FabricaServicioOperaciones` y `ExcepcionServicioOperaciones`. |

- `AplicacionCliente` añade la pestaña «Operaciones guardadas (CU22)» al menú del rol `administrativo`, junto a «Pacientes (CU12)» y «Citas médicas (CU13)». No cambia nada más.
- `GestorOperacionesCliente` comprueba la forma de los datos con el mismo `ValidadorOperacionEnCurso` antes de llamar al servidor, y solo él se prueba con JUnit (DEC-060).
- El servidor y el cliente se prueban con JUnit; el DAO, con H2 en modo MySQL (DEC-093).

### Alternativas consideradas

Reutilizar `ResultadoNotificaciones<T>` o `TareaNotificaciones` de CU02. Se descarta por el mismo motivo que en DEC-107: acoplaría dos casos de uso. Sigue anotado que los `Resultado*` se podrían unificar en una refactorización posterior.

Guardar la operación desde las pantallas de CU12 y CU13 (un botón «Guardar para después» en cada formulario). Se descarta porque obligaría a modificar pantallas de otros casos de uso (DEC-052); queda anotado como posible integración futura.

### Justificación

Mantiene la coherencia con los demás casos de uso y no toca código ajeno: CU22 vive en su propio paquete y en su propia pestaña.

### Estado

✅ Aprobada

---

## DEC-117: La agenda de CU14 es la agenda de realización de un recurso

**Fecha:** 08/12/2026

### Decisión

RF14 habla de «agendas diarias de los médicos», pero el modelo de citas de CU13 agenda por **recurso** (sala o equipo) y no guarda ningún médico (DEC-047 y DEC-062), y DEC-108 pide «las agendas de realización disponibles» para que el médico consulte cuándo puede realizarse una prueba. Por eso la agenda de CU14 se modela por recurso:

- Una agenda es diaria, pertenece a un único recurso del catálogo de CU13 (`idRecurso`) y tiene una jornada (hora de apertura y de cierre), un estado `ABIERTA` o `CERRADA` y una serie de franjas.
- No puede haber dos agendas del mismo recurso para la misma fecha, ni franjas solapadas dentro de una agenda.
- Cada franja está `DISPONIBLE` o `BLOQUEADA`; una franja `BLOQUEADA` no cuenta como disponibilidad.
- La disponibilidad de un recurso en una fecha son sus franjas `DISPONIBLE`. La consulta del médico de DEC-108 y la futura CU15 usan esa disponibilidad.
- CU14 no crea ningún catálogo de médicos: el médico sigue siendo el actor que consulta (DEC-108), no el dueño de la agenda.
- La integración con CU13 es **blanda**: `CitaService` consulta `IAgendaService`. Si existe agenda del recurso para la fecha de la cita, la cita debe caber en una franja `DISPONIBLE` de esa agenda; si no cabe, se rechaza con un código propio (`FUERA_DE_AGENDA`). Si no existe agenda para ese recurso y fecha, se mantiene el horario provisional de DEC-044.
- Cuando existe agenda, esta tiene prioridad sobre DEC-044 para ese recurso y fecha; DEC-044 queda solo como respaldo para los recursos y días sin agenda.
- La cita debe quedar contenida en **una única** franja `DISPONIBLE`; no se permite que cruce de una franja a otra.
- No se modifican `Cita`, `DatosCita`, `ProtocoloCitas` ni la tabla `cita`: la integración se limita a una comprobación adicional en `CitaService`.

### Alternativas consideradas

Modelar la agenda por médico y añadir `id_medico` a la cita de CU13. Se descarta porque reabre un caso de uso ya cerrado y obliga a cambiar el modelo, el esquema, el protocolo, el cliente y las pruebas de CU13, además de exigir un catálogo de médicos que hoy no existe; el coste no encaja en las 22 h de CU14.

Modelar la agenda por médico y aplazar la integración con las citas (dejar CU14 sin efecto sobre CU13). Se descarta porque entrega una agenda que no condiciona nada, mantiene DEC-044 duplicada y deja sin respuesta real la consulta de agendas de DEC-108.

Integración estricta: toda cita exige una agenda con franja disponible y DEC-044 desaparece. Se descarta porque rompería los datos y las pruebas actuales de CU13 y obligaría a crear agendas para todos los recursos y fechas desde el primer día.

### Justificación

Respeta el orden secuencial de las iteraciones (DEC-095) y reutiliza el modelo de recurso que ya tiene CU13, sin migrar la cita ni acoplar CU14 a un catálogo de médicos inexistente. Es la interpretación que hace que la agenda sirva de verdad para lo que pide DEC-108 (agendas de realización) y la que menos código de otros casos de uso toca. La lectura literal de RF14 se documenta aquí para que quede explícita y justificada.

### Consecuencias

- La especificación de CU14 se redacta en términos de recurso (no de médico), con `idRecurso`, jornada y franjas.
- `CitaService` gana un constructor con `IAgendaService`; se conserva el constructor sin él para no romper las pruebas de CU13, donde se aplica solo DEC-044.
- Se añaden las tablas `agenda` y `franja_agenda` al esquema y un bloque de códigos de error propio de CU14 (`AGENDA_YA_EXISTE`, `AGENDA_NO_ENCONTRADA`, `FRANJA_SOLAPADA`, `FRANJA_NO_ENCONTRADA`, `FUERA_DE_AGENDA`).
- DEC-044 se mantiene como respaldo provisional, no se deroga.
- CU15 podrá reutilizar las franjas `DISPONIBLE` para las listas de espera.

### Estado

✅ Aprobada

---

## DEC-118: Modelo de la agenda y de sus franjas

**Fecha:** 08/12/2026

### Decisión

La agenda y sus franjas se modelan en `comun.dominio` con records y enums, para que los compartan el servidor y el cliente:

- `Agenda`: `id`, `idRecurso`, `fecha`, `apertura`, `cierre`, `estado` (`EstadoAgenda`), `observaciones` (máximo 500 caracteres) y `franjas` (`List<FranjaAgenda>`, copiada de forma inmutable). Ofrece `cerrada()`, `franjaQueContiene(inicio, fin)` y `conFranjas(franjas)`.
- `FranjaAgenda`: `id`, `inicio`, `fin`, `estado` (`EstadoFranja`), `motivoBloqueo` (máximo 255 caracteres). Ofrece `disponible()`, `solapaCon(otra)` y `conEstado(estado, motivo)`.
- `DatosAgenda`: `idRecurso`, `fecha`, `apertura`, `cierre` y `observaciones`.
- `DatosFranja`: `inicio`, `fin`, `estado` y `motivoBloqueo`.
- `EstadoAgenda`: `ABIERTA` y `CERRADA`. `EstadoFranja`: `DISPONIBLE` y `BLOQUEADA`.
- `ResultadoAgenda`: `SIN_AGENDA`, `DISPONIBLE` y `NO_DISPONIBLE`.

Las validaciones de forma son: `apertura < cierre`; una franja debe estar dentro de la jornada y cumplir `inicio < fin`; `observaciones` no supera 500 caracteres; `motivoBloqueo` es obligatorio al bloquear (1 a 255 caracteres) y se vacía al desbloquear. Las observaciones son de la agenda; el motivo de bloqueo, de cada franja.

### Alternativas consideradas

Modelar la agenda por médico. Se descarta por DEC-117: no existe catálogo de médicos y la cita de CU13 agenda por recurso.

Guardar las franjas como texto dentro de la agenda. Se descarta porque impide comprobar solapes y disponibilidad con consultas sencillas y complica el protocolo.

### Justificación

Reutiliza el recurso de CU13, encaja con la pantalla (agenda con lista de franjas) y permite comprobar si una cita cabe en una única franja `DISPONIBLE`, que es lo que exige DEC-117.

### Consecuencias

- Las clases viven en `comun.dominio` y las usan el servidor y el cliente.
- `AgendaDAO` traduce las filas de `agenda` y `franja_agenda` a estos records.
- `ProtocoloAgendas` serializa y lee la agenda con sus franjas.

### Estado

✅ Aprobada

---

## DEC-119: Interfaz `IAgendaService` y reglas de negocio de las agendas

**Fecha:** 08/12/2026

### Decisión

El servidor expone `IAgendaService` en `servidor.agendas`:

- `crearAgenda(DatosAgenda)`, `buscarAgenda(idRecurso, fecha)`, `buscarAgendas(idRecurso, desde, hasta)`.
- `cerrarAgenda(id)`, `eliminarAgenda(id)`.
- `anadirFranja(idAgenda, DatosFranja)`, `modificarFranja(idAgenda, idFranja, DatosFranja)`, `bloquearFranja(idAgenda, idFranja, motivo)`, `desbloquearFranja(idAgenda, idFranja)`.
- `consultarDisponibilidad(idRecurso, desde, hasta)` y `comprobar(idRecurso, inicio, fin)`.

Reglas:

- Crear: el recurso existe (si no, `CAMPO_NO_VALIDO` con `idRecurso`), la fecha no es pasada (RN-06), `apertura < cierre`, observaciones de hasta 500 caracteres y no hay otra agenda del mismo recurso y fecha (`AGENDA_YA_EXISTE`). La agenda nace `ABIERTA`.
- Cerrar: la agenda existe; pasa a `CERRADA`. Si ya estaba cerrada, `AGENDA_CERRADA`.
- Eliminar: la agenda existe y se borra con sus franjas. No se comprueba si hay citas: la integración es blanda y, al desaparecer la agenda, ese recurso y fecha vuelven a DEC-044 (DEC-122).
- Añadir, modificar, bloquear o desbloquear una franja: la agenda existe y está `ABIERTA` (si no, `AGENDA_CERRADA`), la franja está dentro de la jornada, `inicio < fin`, no se solapa con otra de la misma agenda (`FRANJA_SOLAPADA`) y el motivo de bloqueo cumple la DEC-118.
- Consultar disponibilidad: devuelve las agendas del rango con solo sus franjas `DISPONIBLE`, sin las agendas `CERRADA`. Si no hay ninguna, devuelve una lista vacía (FA-07).
- `comprobar`: si no hay agenda del recurso y fecha, `SIN_AGENDA`; si la agenda está `CERRADA` o la cita no cabe entera en una única franja `DISPONIBLE`, `NO_DISPONIBLE`; si cabe, `DISPONIBLE`.

Los rechazos lanzan `AgendaException` con `AGENDA_YA_EXISTE`, `AGENDA_NO_ENCONTRADA`, `AGENDA_CERRADA`, `FRANJA_SOLAPADA` o `FRANJA_NO_ENCONTRADA`, además de los códigos generales de campo. `AgendaService` depende de `AgendaDAO`; este lee la tabla `recurso` directamente para comprobar el recurso, sin depender de `ICitaService` y sin crear un ciclo con la integración de DEC-122.

### Alternativas consideradas

Poner las reglas en `AgendaDAO`. Se descarta porque mezclaría persistencia y negocio y dificultaría las pruebas.

Bloquear el borrado de una agenda o de una franja con citas `PROGRAMADA`. Se descarta porque la integración de DEC-117 es blanda y porque obligaría a que `AgendaService` dependiera de `ICitaService`, creando un ciclo (`CitaService` ya depende de `IAgendaService`). Se documenta que, al borrar, ese recurso y fecha vuelven a DEC-044.

### Justificación

Mantiene la separación entre interfaz, servicio y acceso a datos que ya usan CU12, CU13 y CU22, y deja la integración con CU13 en una sola comprobación adicional.

### Consecuencias

- `CitaService` pasa a depender de `IAgendaService` (DEC-122).
- `AgendaDAO` implementa las consultas y las transacciones de solapes.
- Las pruebas del servicio usan H2 y dobles de `AgendaDAO` cuando conviene.

### Estado

✅ Aprobada

---

## DEC-120: Operaciones del protocolo y errores de CU14

**Fecha:** 08/12/2026

### Decisión

`ProtocoloAgendas` (en `comun.protocolo`) define estas operaciones, con el mismo formato y escape que `Protocolo` (DEC-057):

- `CREAR_AGENDA;idRecurso;fecha;apertura;cierre;observaciones`.
- `BUSCAR_AGENDA;idRecurso;fecha`.
- `BUSCAR_AGENDAS;idRecurso;desde;hasta`.
- `CERRAR_AGENDA;id` y `ELIMINAR_AGENDA;id`.
- `ANADIR_FRANJA;idAgenda;inicio;fin;estado;motivo`.
- `MODIFICAR_FRANJA;idAgenda;idFranja;inicio;fin;estado;motivo`.
- `BLOQUEAR_FRANJA;idAgenda;idFranja;motivo` y `DESBLOQUEAR_FRANJA;idAgenda;idFranja`.
- `CONSULTAR_DISPONIBILIDAD;idRecurso;desde;hasta`.

Fechas en ISO (`aaaa-mm-dd`), horas en `hh:mm` y campos vacíos como «no indicado». La agenda se envía como `id;idRecurso;fecha;apertura;cierre;estado;observaciones;n;franja…`, donde cada franja es `id;inicio;fin;estado;motivoBloqueo`; las listas van precedidas de su número de elementos, como en CU13. `ELIMINAR_AGENDA` responde `OK` sin datos.

El catálogo de recursos se sigue pidiendo con `LISTAR_RECURSOS`, la operación que ya registra CU13 en `OperacionesCitas`; CU14 no la registra otra vez porque `ManejadorPeticiones` rechaza nombres duplicados.

Se añade un bloque `// --- CU14 ---` a `CodigoError`, después del bloque de CU22, con `AGENDA_YA_EXISTE`, `AGENDA_NO_ENCONTRADA`, `AGENDA_CERRADA`, `FRANJA_SOLAPADA`, `FRANJA_NO_ENCONTRADA` y `FUERA_DE_AGENDA`. El recurso inexistente se comunica con `CAMPO_NO_VALIDO` e `idRecurso`, como hace CU13.

### Alternativas consideradas

Registrar un `LISTAR_RECURSOS` propio de CU14. Se descarta porque el nombre ya está registrado por CU13 y `ManejadorPeticiones` lanza `IllegalStateException` al duplicarlo.

Una operación genérica `AGENDA;acción;…`. Se descarta porque el resto de casos de uso usa una operación por acción y así el cliente y el servidor comparten constantes.

### Justificación

Sigue el patrón de `ProtocoloCitas` y `ProtocoloOperaciones`, y reutiliza lo que ya existe para no duplicar el catálogo de recursos.

### Consecuencias

- `OperacionesAgendas` registra las operaciones y convierte `AgendaException` en `ERROR;código;detalle`.
- El cliente `ServicioAgendasSocket` compone y lee estas líneas.
- `FUERA_DE_AGENDA` lo usa también la integración de CU13 (DEC-122).

### Estado

✅ Aprobada

---

## DEC-121: Tablas `agenda` y `franja_agenda`

**Fecha:** 08/12/2026

### Decisión

Se añaden al esquema dos tablas:

- `agenda`: `id`, `id_recurso`, `fecha`, `apertura`, `cierre`, `estado` (`ABIERTA`/`CERRADA`), `observaciones` (`VARCHAR(500)`, opcional). Clave primaria `id`; `UNIQUE (id_recurso, fecha)` para que no haya dos agendas del mismo recurso y día; clave ajena a `recurso`; `CHECK` de estado y de `apertura < cierre`.
- `franja_agenda`: `id`, `id_agenda`, `inicio`, `fin`, `estado` (`DISPONIBLE`/`BLOQUEADA`), `motivo_bloqueo` (`VARCHAR(255)`, opcional). Clave primaria `id`; clave ajena a `agenda` con `ON DELETE CASCADE`; `CHECK` de estado y de `inicio < fin`; índice `(id_agenda, inicio, fin)`.

No se añade clave ajena a `cita`: la integración es blanda (DEC-117) y la agenda no debe atar el esquema de CU13. El SQL debe ser compatible con H2 en modo MySQL (DEC-093).

### Alternativas consideradas

Guardar las franjas como JSON o texto en la propia agenda. Se descarta por la dificultad de comprobar solapes y disponibilidad con SQL y por el coste de mantener ese formato.

Poner la clave ajena de `franja_agenda` a `cita`. Se descarta porque una franja no pertenece a una cita y porque rompería la independencia entre CU13 y CU14.

### Justificación

Dos tablas sencillas permiten consultar la agenda por recurso y fecha, comprobar solapes y filtrar franjas `DISPONIBLE` con SQL, y encajan con el patrón de `01_esquema.sql`.

### Consecuencias

- `01_esquema.sql` gana la sección de CU14 y `02_datos.sql` puede añadir agendas de ejemplo.
- `AgendaDAO` inserta, actualiza y borra con JDBC; el borrado de la agenda elimina sus franjas en cascada.
- Las pruebas del servidor ejecutan el mismo esquema sobre H2.

### Estado

✅ Aprobada

---

## DEC-122: Integración de la agenda con las citas de CU13

**Fecha:** 08/12/2026

### Decisión

La integración se limita a una comprobación adicional en `CitaService`, que pasa a tener un `IAgendaService`:

- Se conservan los cuatro constructores actuales; todos delegan en un constructor completo `(dao, pacientes, reloj, solicitudes, agendas)` con `agendas = null` cuando no se indica. Se añade un constructor de producción `(dao, pacientes, solicitudes, agendas)` que usa el reloj del sistema.
- `comprobarCita` sustituye la llamada directa a `dentroDeHorario` por `comprobarHorario`:
  - si `agendas == null`, se aplica DEC-044 como hasta ahora;
  - si `comprobar` devuelve `SIN_AGENDA`, se aplica DEC-044;
  - si devuelve `DISPONIBLE`, la cita sigue;
  - si devuelve `NO_DISPONIBLE`, se lanza `CitaException(FUERA_DE_AGENDA, inicio)`.
- Una agenda `CERRADA` se trata como `NO_DISPONIBLE`: no se puede citar en ella.
- La cita debe caber entera en una única franja `DISPONIBLE`; no se permite que cruce de una franja a otra.
- No se modifican `Cita`, `DatosCita`, `ProtocoloCitas` ni la tabla `cita`. `AgendaDAO` lee `recurso` directamente para comprobar que existe, sin depender de `ICitaService` y sin crear un ciclo.
- En `Servidor.crear`, tras el cableado de CU22, se crea `AgendaService` con `AgendaDAO`, se pasa a `CitaService` y se registran las operaciones de CU14 con `OperacionesAgendas`.
- El borrado de una agenda o de una franja no se bloquea por tener citas: al desaparecer la agenda, ese recurso y fecha vuelven a DEC-044. El antiguo CA-09 del issue, que pedía bloquear el borrado, queda obsoleto frente a DEC-117.

### Alternativas consideradas

Integración estricta: toda cita exige agenda y DEC-044 desaparece. Se descarta porque rompe los datos y las pruebas de CU13 y obliga a crear agendas para todos los recursos y fechas desde el primer día.

Añadir `id_medico` a `Cita` y modelar la agenda por médico. Se descarta por DEC-117 y por el coste de reabrir CU13.

Bloquear el borrado con citas. Se descarta por el ciclo `CitaService → IAgendaService → ICitaService` y porque la integración blanda ya define el comportamiento al desaparecer la agenda.

### Justificación

Es la forma de que la agenda condicione de verdad la asignación de citas sin tocar el modelo ni las pruebas de CU13, y deja DEC-044 como respaldo para los recursos y días sin agenda.

### Consecuencias

- Las pruebas actuales de CU13 siguen pasando con `agendas = null`.
- Se añaden pruebas de integración: `SIN_AGENDA` mantiene DEC-044, `DISPONIBLE` permite la cita y `NO_DISPONIBLE` la rechaza con `FUERA_DE_AGENDA`.
- `CitaService` gana un constructor y un método privado; no cambia su interfaz `ICitaService`.
- La agenda tiene prioridad sobre DEC-044 para ese recurso y fecha.

### Estado

✅ Aprobada

---

## DEC-123: Estructura del cliente y cableado de CU14

**Fecha:** 08/12/2026

### Decisión

El cliente sigue el patrón de CU13 y CU22:

- Presentación JavaFX: `PantallaAgendas` (administración), `PantallaDisponibilidad` (médico), `FormularioAgenda` y `FormularioFranja`; FXML `PantallaAgendas.fxml` y `PantallaDisponibilidad.fxml`.
- Lógica: `GestorAgendasCliente`, `EntradaAgenda`, `EntradaFranja`, `ResultadoAgendas<T>`, `MensajesAgendas` y `FormatosAgendas`. El gestor valida formatos y traduce los errores del servidor; las reglas de negocio las decide el servidor.
- Servicio: `ServicioAgendas` con `ServicioAgendasSocket` y `ServicioAgendasEnMemoria`, más `FabricaServicioAgendas` y `ExcepcionServicioAgendas`. El servicio socket reutiliza `LISTAR_RECURSOS` de `ProtocoloCitas` para el catálogo de recursos.
- `AplicacionCliente` añade `PANTALLA_AGENDAS = "agendas"` y `PANTALLA_DISPONIBILIDAD = "disponibilidad"`, una pestaña «Agendas (CU14)» en el menú administrativo y otra «Disponibilidad (CU14)» en el menú del médico.
- En `Servidor.crear`, tras CU22, se registran `OperacionesAgendas` y se pasa `IAgendaService` a `CitaService` (DEC-122).

### Alternativas consideradas

Reutilizar `ServicioCitas` para las agendas. Se descarta porque mezclaría dos protocolos y dos responsabilidades en una interfaz ya cerrada.

No ofrecer `ServicioAgendasEnMemoria`. Se descarta porque el resto de casos de uso permiten probar el cliente sin servidor y CU14 debe hacer lo mismo.

### Justificación

Mantiene la misma separación presentación / lógica / servicio que el resto del cliente, permite probar el gestor con JUnit y deja la pantalla del médico en modo de solo lectura.

### Consecuencias

- Se añaden las clases y FXML indicados al módulo `cliente`.
- El menú administrativo y el del médico ganan una pestaña; también se puede abrir cada pantalla con `-Dradiodiagnostico.pantalla=agendas` o `disponibilidad`.
- El modo sin servidor usa `ServicioAgendasEnMemoria` con datos de ejemplo.

### Estado

✅ Aprobada

---

## DEC-124: Operaciones del protocolo de CU08 y detalle de la solicitud

**Fecha:** 09/12/2026

### Decisión

DEC-109 deja para el diseño de CU08 la operación de sockets que cancela una solicitud. Además, el detalle de una solicitud (flujo 6.2) necesita datos que `OBTENER_SOLICITUD` de CU06 no envía: el nombre del tipo de prueba y, si está citada, la cita y el nombre de su recurso. Por eso CU08 añade al módulo `comun`:

- `DetalleSolicitud` (`comun.dominio`): record con `solicitud` (obligatoria), `nombreTipoPrueba`, `cita` (`null` si no tiene) y `nombreRecurso` (vacío si no hay cita). Ofrece `tieneCita()` y `sinCita(solicitud, nombreTipoPrueba)`.
- `ProtocoloGestionSolicitudes` (`comun.protocolo`), con el mismo formato y escape que `Protocolo` (DEC-057):
  - `OBTENER_DETALLE_SOLICITUD;idMedico;idSolicitud` responde `OK;<solicitud>;nombreTipoPrueba;n;[<cita>;nombreRecurso]`. `n` vale `0` si la solicitud no tiene cita y `1` si la tiene; solo entonces siguen la cita y el nombre del recurso. La cita va precedida de su número, como las listas de CU06 y CU13.
  - `CANCELAR_SOLICITUD;idMedico;idSolicitud` responde `OK;<solicitud>` con la solicitud ya `CANCELADA`.
  - `MOTIVO_CANCELACION = "Solicitud cancelada por el médico"` (RN-04).
- La solicitud viaja con los 10 campos de `ProtocoloSolicitudes` (DEC-084) y la cita con los 9 de `ProtocoloCitas`. La búsqueda reutiliza `BUSCAR_SOLICITUDES` de CU06 (DEC-083) y los errores se envían con `ProtocoloSolicitudes.respuestaError`.
- No se añaden códigos de error: CU08 usa `CAMPO_NO_VALIDO`, `SOLICITUD_NO_ENCONTRADA`, `SOLICITUD_NO_MODIFICABLE`, `CITA_NO_MODIFICABLE`, `SIN_CONEXION` y `RESPUESTA_NO_VALIDA`, que ya existen.
- La consulta de las agendas de realización disponibles (RN-07, DEC-108) no se añade a CU08: la ofrece CU14 al médico en la pestaña «Disponibilidad (CU14)» con `CONSULTAR_DISPONIBILIDAD` (DEC-123).

### Alternativas consideradas

Ampliar `OBTENER_SOLICITUD` de CU06 con la cita y los nombres. Se descarta porque cambiaría la respuesta que ya leen el servidor y el cliente de CU06, y DEC-083 pide reutilizar CU06 sin modificarlo.

Que el cliente pida por separado la solicitud, la cita (`BUSCAR_CITAS`) y los catálogos (`LISTAR_TIPOS_PRUEBA`, `LISTAR_RECURSOS`). Se descarta porque son cuatro peticiones para una sola pantalla y porque `BUSCAR_CITAS` es una operación del personal administrativo que no comprueba que la solicitud sea del médico (RN-01).

Enviar siempre los campos de la cita, vacíos si no hay. Se descarta porque obligaría a leer una cita con campos vacíos; con `n` se sigue el mismo criterio que las listas.

Integrar la consulta de agendas en el detalle de CU08. Se descarta porque CU14 ya la ofrece al médico y duplicaría pantalla y protocolo.

### Justificación

Una sola petición da al médico todo el detalle y la comprobación de que la solicitud es suya se hace en el servidor (RN-01, requisito de confidencialidad). Reutiliza los formatos de CU06 y CU13 sin modificar su código.

### Consecuencias

- `comun` gana `DetalleSolicitud` y `ProtocoloGestionSolicitudes`; no cambia ninguna clase existente.
- El servidor registra `OBTENER_DETALLE_SOLICITUD` y `CANCELAR_SOLICITUD` en `OperacionesGestionSolicitudes`, y el cliente las usa en `ServicioGestionSolicitudesSocket`.
- RN-07 de la especificación de CU08 queda cubierta por CU14 (DEC-123).

### Estado

✅ Aprobada

---

## DEC-125: Cálculo de los informes operativos

**Fecha:** 12/12/2026

### Decisión

RF16 pide informes de ocupación de las agendas, tiempos de espera y cancelaciones, pero no dice cómo se calculan. CU16 usa estas reglas:

- **Periodo.** `desde` y `hasta` son obligatorias e incluyen el día completo. `hasta` puede ser futura.
- **Ocupación, por recurso.**
  - Tiempo disponible: suma de las franjas `DISPONIBLE` de las agendas del periodo, estén `ABIERTA` o `CERRADA`.
  - Tiempo ocupado: suma de la duración de las citas `PROGRAMADA` o `REALIZADA` que caben enteras en una de esas franjas.
  - Las demás citas no canceladas se cuentan aparte como «fuera de agenda», por ejemplo las de los días sin agenda (DEC-044 y DEC-122).
  - Sin tiempo disponible no hay porcentaje. Se distingue «sin agenda» de «sin franjas disponibles».
- **Tiempos de espera, por tipo de prueba y prioridad.**
  - Se incluyen las entradas de la lista de espera (CU15) cuya fecha de entrada está en el periodo, salvo las `RETIRADA`.
  - Una entrada `ASIGNADA` espera desde su fecha de entrada hasta su fecha de resolución; una `EN_ESPERA`, hasta el día actual. Los dos grupos se muestran por separado.
  - Una entrada `EN_ESPERA` cuya solicitud ya no está `PENDIENTE_DE_CITAR` no se incluye.
  - La espera se mide en días naturales entre las dos fechas, sin contar las horas.
- **Cancelaciones, por tipo de prueba.**
  - Las citas se asignan al periodo por su fecha de inicio.
  - Los motivos se agrupan en `GrupoMotivo`: `PACIENTE` (CU01), `MEDICO` (CU08), `BAJA_PACIENTE` (CU12) y `OTROS`. El texto libre no se envía al cliente.

### Alternativas consideradas

Contar las cancelaciones por la fecha en que se cancelaron. Se descarta porque la tabla `cita` no guarda esa fecha y habría que cambiar CU13.

No contar las agendas `CERRADA`. Se descarta porque cerrar una agenda impide citar en ella, pero sus citas se mantienen: la ocupación de un día pasado cambiaría al cerrar su agenda.

Mostrar el motivo de cancelación tal como se escribió. Se descarta porque es texto libre: no se podría agrupar y podría contener datos personales.

### Justificación

Cada indicador tiene una única regla que se puede comprobar con datos conocidos. Las reglas usan solo datos que ya existen, así que CU16 no obliga a cambiar CU13, CU14 ni CU15.

### Consecuencias

- Las citas que CU15 cancela por un conflicto técnico se cuentan en `OTROS`. Reprogramar una cita no cuenta como cancelación (DEC-045).
- Si se borra una agenda (DEC-122), su tiempo desaparece del informe y sus citas pasan a «fuera de agenda».
- Si cambia el texto fijo de un motivo en CU01, CU08 o CU12, CU16 sigue funcionando, porque usa sus constantes, pero las citas antiguas pasarían a `OTROS`.

### Estado

✅ Aprobada

---

## DEC-126: Servicio y consulta de solo lectura de CU16

**Fecha:** 12/12/2026

### Decisión

CU16 tiene su propio paquete `servidor.informesoperativos`, separado de `servidor.informes` (informes clínicos de CU09):

| Clase | Responsabilidad |
|---|---|
| `IInformeOperativoService` / `InformeOperativoService` | Valida los criterios, pide los datos al DAO y los pasa a la calculadora. |
| `IInformeOperativoDAO` / `InformeOperativoDAO` | Cuatro consultas `SELECT`, una por conjunto de datos. Solo lee las columnas necesarias: nunca el DNI ni el nombre del paciente. |
| `CalculadoraInformes` | Reglas de la DEC-125, sin acceso a la base de datos. |
| `InformeOperativoException` | Código de error y campo. |

- El DAO lee `agenda`, `franja_agenda`, `cita`, `lista_espera` y `solicitud`. No escribe en ninguna tabla. Es el mismo criterio que CU03 (DEC-100).
- Los recursos y los tipos de prueba se obtienen con `ICitaService.listarRecursos()` y `listarTiposPrueba()`, que ya existen e incluyen los tipos inactivos.
- El servicio recibe un `Clock` para calcular la espera hasta hoy y poder probarla con una fecha fija.

### Alternativas consideradas

Usar `IAgendaService.buscarAgendas`, `ICitaService.buscarCitas` e `IListaEsperaService.buscarEntradas`. Se descarta porque devuelven las citas y las entradas completas, con el DNI; la lista de espera no se puede filtrar por fecha y habría que pedir el estado de cada solicitud por separado.

Calcular los totales en SQL. Se descarta porque las funciones de fechas de MySQL y de H2, que se usa en las pruebas (DEC-093), no son iguales, y porque las reglas quedarían repartidas en consultas difíciles de probar.

### Justificación

Las reglas quedan en una clase que se prueba sin base de datos, y los datos personales no salen de la base de datos. A cambio, si cambian esas tablas, hay que revisar `InformeOperativoDAO`.

### Estado

✅ Aprobada

---

## DEC-127: Operaciones del protocolo de sockets para CU16

**Fecha:** 12/12/2026

### Decisión

Se añaden tres operaciones en `ProtocoloInformesOperativos` (módulo `comun`), con el formato y el escape de la DEC-057. Las fechas son `aaaa-mm-dd` y el filtro vacío no restringe:

| Petición | Respuesta correcta |
|---|---|
| `INFORME_OCUPACION;desde;hasta;idRecurso` | `OK;n;<ocupación>…` |
| `INFORME_ESPERAS;desde;hasta;idTipoPrueba` | `OK;n;<espera>…` |
| `INFORME_CANCELACIONES;desde;hasta;idTipoPrueba` | `OK;n;<cancelación>…` |

- `<ocupación>` son 6 campos: `idRecurso;recurso;agendas;minutosDisponibles;minutosOcupados;citasFueraDeAgenda`.
- `<espera>` son 9 campos: `idTipoPrueba;tipoPrueba;prioridad;asignadas;diasAsignadas;maximoAsignadas;enEspera;diasEnEspera;maximoEnEspera`.
- `<cancelación>` son 7 campos: `idTipoPrueba;tipoPrueba;totalCitas;paciente;medico;bajaPaciente;otros`.
- Se envían totales, no medias ni porcentajes: los calculan los propios registros de `comun`, con el mismo código en el cliente y en el servidor.
- La ocupación devuelve siempre una línea por recurso, también si no tiene agenda. Las esperas y las cancelaciones solo devuelven líneas con datos; `n` vale `0` si no hay ninguna.
- Las listas para los filtros reutilizan `LISTAR_RECURSOS` y `LISTAR_TIPOS_PRUEBA` de CU13 (DEC-065).

No se crean códigos de error: se usan `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO`, con el campo `desde`, `hasta`, `idRecurso` o `idTipoPrueba`.

### Alternativas consideradas

Una sola operación `GENERAR_INFORME` con el tipo como campo. Se descarta porque cada informe devuelve campos distintos y habría que interpretar la respuesta según la petición.

### Justificación

Mantiene la forma del resto de protocolos y evita tocar `CodigoError`, que comparten todos.

### Estado

✅ Aprobada

---

## DEC-128: Estructura del cliente de CU16

**Fecha:** 12/12/2026

### Decisión

El cliente sigue la misma estructura en capas que los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaInformesOperativos` (+ FXML) y `TareaInformesOperativos`. Sin lógica. |
| Lógica (`logica`) | `GestorInformesOperativosCliente`, `ResultadoInformesOperativos<T>`, `MensajesInformesOperativos` y `FormatosInformesOperativos`. |
| Servicio de red (`servicio`) | `ServicioInformesOperativos` (interfaz), `ServicioInformesOperativosSocket`, `ServicioInformesOperativosEnMemoria`, `FabricaServicioInformesOperativos` y `ExcepcionServicioInformesOperativos`. |

- Una sola pantalla con una lista para elegir el informe. Al cambiarlo, cambian el filtro (recurso o tipo de prueba) y las columnas de la tabla; las fechas se conservan.
- Se abre desde la pestaña «Informes operativos (CU16)» del rol administrativo o con `-Dradiodiagnostico.pantalla=informesoperativos`.
- El gestor comprueba el periodo con el mismo `ValidadorInformeOperativo` de `comun` que usa el servidor.

### Alternativas consideradas

Tres pantallas, una por informe. Se descarta porque comparten el periodo, el botón y los mensajes, y el menú administrativo ya tiene cinco pestañas.

### Justificación

Repite una estructura que el equipo conoce y deja toda la lógica fuera de JavaFX, donde se puede probar (DEC-060).

### Estado

✅ Aprobada

---

## DEC-129: Cálculo de las estadísticas del médico

**Fecha:** 12/12/2026

### Decisión

RF11 pide estadísticas de las solicitudes del médico, con tiempos de espera, uso de recursos y adherencia al seguimiento, pero no dice cómo se calculan. CU11 usa estas reglas:

- **Qué entra.** Las solicitudes (CU06) del médico que consulta cuya fecha de solicitud está en el periodo, en cualquier estado. `desde` y `hasta` son obligatorias e incluyen el día completo. Se puede filtrar por un tipo de prueba.
- **Solicitudes y adherencia, por tipo de prueba.**
  - Se cuentan por estado: `PENDIENTE_DE_CITAR`, `CITADA`, `REALIZADA` y `CANCELADA`. El cliente añade una línea «Total».
  - **Adherencia** = realizadas / (realizadas + canceladas), en porcentaje. Las pendientes y las citadas no cuentan porque todavía no se sabe si se harán. Sin ninguna terminada, no hay porcentaje.
- **Tiempos de espera, por tipo de prueba y prioridad.** En días naturales desde el día de la solicitud, sin contar las horas, y nunca negativos:
  - hasta el día de la cita, de las solicitudes que tienen una cita no cancelada (CU13);
  - hasta el día en que se hizo la prueba, de las que tienen una prueba `REALIZADA` (CU10);
  - hasta hoy, de las que siguen `PENDIENTE_DE_CITAR`.
  - Los tres grupos se muestran por separado, con la media, el número de solicitudes y la máxima.
- **Uso de recursos, por recurso.** Número de citas no canceladas de esas solicitudes y suma de su duración. El cliente muestra también qué parte del total supone cada recurso.

### Alternativas consideradas

Calcular la adherencia solo con los seguimientos de CU07. Se descarta por ahora porque CU07 todavía no está en `develop` y no se sabe cómo guardará la relación entre el seguimiento y sus solicitudes. Como CU07 crea solicitudes normales de CU06 (DEC-083), sus solicitudes ya entran en estas cuentas.

Medir la espera hasta la entrada en la lista de espera (CU15). Se descarta porque no todas las solicitudes pasan por la lista de espera; la fecha de la solicitud la tienen todas.

### Justificación

Cada indicador tiene una única regla que se puede comprobar con datos conocidos y usa solo datos que ya existen, así que CU11 no obliga a cambiar CU06, CU10 ni CU13.

### Consecuencias

- Cuando CU07 esté integrado, se podrá añadir una adherencia solo de los seguimientos sin cambiar las demás estadísticas.
- Una solicitud realizada suele tener cita y prueba, así que cuenta en la espera hasta la cita y en la espera hasta la prueba.
- Si CU13 cancela la cita y la solicitud vuelve a `PENDIENTE_DE_CITAR` (DEC-089), pasa al grupo «sin cita».

### Estado

✅ Aprobada

---

## DEC-130: Servicio y consulta de solo lectura de CU11

**Fecha:** 12/12/2026

### Decisión

CU11 tiene su propio paquete `servidor.estadisticas`:

| Clase | Responsabilidad |
|---|---|
| `IEstadisticasService` / `EstadisticasService` | Valida la consulta, pide las solicitudes al DAO y las pasa a la calculadora. |
| `IEstadisticasDAO` / `EstadisticasDAO` | Una consulta `SELECT` sobre `solicitud`, con `LEFT JOIN` a `cita` (solo si no está cancelada) y a `prueba` (solo si está realizada). No lee el DNI ni el nombre del paciente. |
| `CalculadoraEstadisticas` | Reglas de la DEC-129, sin acceso a la base de datos. |
| `DatoSolicitudMedico` | Una fila de la consulta. |
| `EstadisticasException` | Código de error y campo. |

- El médico solo ve sus solicitudes: la consulta filtra por `id_medico` (RN-01). Mientras no exista CU23, el médico es el identificador provisional de CU06 (DEC-072).
- La validación está en `comun` (`ValidadorEstadisticas`) y reutiliza sin cambios la del médico de CU06 (`ValidadorSolicitud`) y la del periodo de CU16 (`ValidadorInformeOperativo`).
- Los tipos de prueba y los recursos se obtienen con `ICitaService.listarTiposPrueba()` y `listarRecursos()` (CU13), sin cambiarlos. Un tipo de prueba que no existe es `CAMPO_NO_VALIDO`.
- El servicio recibe un `Clock` para calcular la espera hasta hoy y poder probarla con una fecha fija.
- No hay tablas nuevas ni códigos de error nuevos.

### Alternativas consideradas

Usar `ISolicitudService.buscarSolicitudes` (CU06) y pedir la cita y la prueba de cada solicitud. Se descarta porque serían muchas consultas y devolverían datos del paciente que CU11 no necesita.

Calcular los totales en SQL. Se descarta por lo mismo que en CU16 (DEC-126): las funciones de fechas de MySQL y H2 no son iguales y las reglas serían difíciles de probar.

### Justificación

Es la misma estructura que CU03 (DEC-100) y CU16 (DEC-126): las reglas se prueban sin base de datos y los datos personales no salen de ella.

### Estado

✅ Aprobada

---

## DEC-131: Operaciones del protocolo de sockets para CU11

**Fecha:** 12/12/2026

### Decisión

Tres operaciones nuevas en `ProtocoloEstadisticas`, con el formato de `Protocolo` (DEC-057). Las tres llevan los mismos argumentos: `idMedico;desde;hasta;idTipoPrueba`, con las fechas en `aaaa-mm-dd` y el tipo de prueba vacío para «todos».

| Petición | Respuesta | Campos por línea |
|---|---|---|
| `ESTADISTICAS_SOLICITUDES` | `OK;n;<línea>…` | 6: `idTipoPrueba;tipoPrueba;pendientes;citadas;realizadas;canceladas` |
| `ESTADISTICAS_ESPERAS` | `OK;n;<línea>…` | 12: `idTipoPrueba;tipoPrueba;prioridad` y, para la espera hasta la cita, hasta la prueba y sin cita, `numero;totalDias;maximoDias` |
| `ESTADISTICAS_RECURSOS` | `OK;n;<línea>…` | 4: `idRecurso;recurso;citas;minutos` |

- Errores: `ERROR;CAMPO_OBLIGATORIO;<campo>` y `ERROR;CAMPO_NO_VALIDO;<campo>`, con `idMedico`, `desde`, `hasta` o `idTipoPrueba`. Un número de argumentos distinto de 4 es `PETICION_NO_VALIDA`.
- La línea «Total» y los porcentajes no viajan: los calcula el cliente con `LineaSolicitudesMedico` y `LineaUsoRecurso`.
- El filtro de tipos de prueba usa `LISTAR_TIPOS_PRUEBA`, que ya existe (CU13).

### Alternativas consideradas

Una sola operación que devuelva las tres estadísticas. Se descarta porque el médico consulta una cada vez y la respuesta sería más larga y más difícil de leer.

### Justificación

Sigue el mismo patrón que CU16 (DEC-127), que el equipo ya conoce.

### Estado

✅ Aprobada

---

## DEC-132: Estructura del cliente de CU11

**Fecha:** 12/12/2026

### Decisión

El cliente sigue la misma estructura en capas que los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaEstadisticas` (+ FXML) y `TareaEstadisticas`. Sin lógica. |
| Lógica (`logica`) | `GestorEstadisticasCliente`, `ResultadoEstadisticas<T>`, `MensajesEstadisticas` y `FormatosEstadisticas`. |
| Servicio de red (`servicio`) | `ServicioEstadisticas` (interfaz), `ServicioEstadisticasSocket`, `ServicioEstadisticasEnMemoria`, `FabricaServicioEstadisticas` y `ExcepcionServicioEstadisticas`. |

- Una sola pantalla con una lista para elegir la estadística; al cambiarla cambian las columnas de la tabla y se conservan las fechas y el filtro.
- Se abre desde la pestaña «Mis estadísticas (CU11)» del rol médico, o con `-Dradiodiagnostico.pantalla=estadisticas`.
- El médico es el de `-Dradiodiagnostico.medico` (por defecto `medico1`). Se añade esa propiedad a las opciones de `javafx:run` en `cliente/pom.xml`, porque hasta ahora no se pasaba.

### Alternativas consideradas

Tres pantallas, una por estadística. Se descarta porque comparten el periodo, el filtro y los mensajes, y el menú del médico ya tiene cinco pestañas.

### Justificación

Repite la estructura de CU16 (DEC-128) y deja toda la lógica fuera de JavaFX, donde se puede probar (DEC-060).

### Estado

✅ Aprobada

---

## DEC-133: Alcance y cálculo de las estadísticas globales

**Fecha:** 13/12/2026

### Decisión

CU21 generaliza las estadísticas del médico (CU11) a todo el sistema, para el administrador del sistema, y no repite los informes operativos de CU16. Ofrece cuatro estadísticas de las solicitudes de todos los médicos en un periodo, con un filtro opcional por tipo de prueba:

- **Solicitudes y adherencia, tiempos de espera y uso de recursos:** las mismas de CU11, con las mismas reglas de cálculo (DEC-129), sin limitarse a un médico.
- **Uso por médico:** una línea por médico con el total de sus solicitudes, cuántas hay en cada estado y su adherencia. Solo se muestra el identificador provisional del médico (DEC-072), nunca datos de los pacientes.

Para las mismas solicitudes, el total global coincide con la suma de lo que ve cada médico en CU11. La adherencia del uso por médico usa la misma fórmula que CU11 (realizadas entre realizadas y canceladas).

### Alternativas consideradas

Repetir también la ocupación y las cancelaciones de CU16. Se descarta porque el requisito RF21 no lo pide, esos informes ya existen para el personal administrativo y la profesora pide no programar de más.

### Justificación

Es el menor cambio que cumple RF21 y deja una sola definición de cada indicador, para que las estadísticas del médico y las globales no se contradigan. El principio de responsabilidad única se mantiene: las reglas están en `CalculadoraEstadisticas`, que CU21 no modifica.

### Estado

✅ Aprobada

---

## DEC-134: Servicio y consulta de solo lectura de CU21

**Fecha:** 13/12/2026

### Decisión

- Interfaz nueva `IEstadisticasGlobalesService` en el paquete `servidor.estadisticasglobales`, con `solicitudes`, `esperas`, `recursos` y `medicos`, que reciben `desde`, `hasta` e `idTipoPrueba` y devuelven datos ya agregados. Su implementación `EstadisticasGlobalesService` depende de interfaces (`IEstadisticasDAO`, `IUsoMedicosDAO`, `ICitaService`) y de un `Clock`.
- Reutiliza sin modificar `CalculadoraEstadisticas` y `EstadisticasException` (CU11), `ValidadorInformeOperativo.validarPeriodo` (CU16) y `ICitaService.listarTiposPrueba` y `listarRecursos` (CU13).
- `IEstadisticasDAO.solicitudes` admite `idMedico` nulo, que significa «todos los médicos». CU11 sigue pasando siempre un médico, y su servicio lo exige (RN-01 de CU11).
- Interfaz nueva `IUsoMedicosDAO` con su `UsoMedicosDAO`: un `SELECT ... GROUP BY id_medico, estado` que cuenta en la base de datos, sin traer las filas.
- Solo se lee con `SELECT` (solicitud, cita y prueba). No hay tablas ni códigos de error nuevos, y ninguna consulta pide el DNI ni el nombre del paciente.

### Alternativas consideradas

Hacer opcional el médico en `IEstadisticasService`. Se descarta porque obligaría al médico a depender de operaciones del administrador (segregación de interfaces) y debilitaría la regla de que el médico solo ve lo suyo. Copiar la consulta de CU11 en un DAO propio. Se descarta por duplicar unas treinta líneas de SQL y de lectura de filas.

### Justificación

Principios: responsabilidad única (cálculo, lectura y servicio separados), abierto/cerrado (se extiende CU11 con un servicio nuevo y un filtro opcional), segregación de interfaces y inversión de dependencias (el servicio solo conoce interfaces). Escribe lo mínimo que CU11 no tiene.

### Estado

✅ Aprobada

---

## DEC-135: Operaciones del protocolo de sockets para CU21

**Fecha:** 13/12/2026

### Decisión

`ProtocoloEstadisticasGlobales`, en `comun`, sigue el formato de DEC-057 con cuatro operaciones: `ESTADISTICAS_GLOBALES_SOLICITUDES`, `ESTADISTICAS_GLOBALES_ESPERAS`, `ESTADISTICAS_GLOBALES_RECURSOS` y `ESTADISTICAS_GLOBALES_MEDICOS`.

- Petición: tres argumentos, `desde` y `hasta` (`aaaa-mm-dd`) e `idTipoPrueba` (vacío si no hay filtro). No lleva médico.
- Respuesta de las tres primeras: la misma que en CU11, con los métodos de `ProtocoloEstadisticas`.
- Respuesta de `ESTADISTICAS_GLOBALES_MEDICOS`: `OK;n;` y, por cada línea, `idMedico;pendientes;citadas;realizadas;canceladas`. El dato nuevo es el record `LineaUsoMedico`.
- Errores: los de CU11 (`CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el campo), `PETICION_NO_VALIDA` y `ERROR_INTERNO`.

### Alternativas consideradas

Reutilizar las operaciones de CU11 con un médico vacío. Se descarta porque en CU11 el médico es obligatorio y se confundirían las dos peticiones.

### Justificación

Cada caso de uso tiene sus operaciones (DEC-057), y reutilizar las respuestas evita duplicar su formato.

### Estado

✅ Aprobada

---

## DEC-136: Estructura del cliente de CU21 y rol de administrador

**Fecha:** 13/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaEstadisticasGlobales` (+ FXML). Sin lógica. Usa `TareaEstadisticas` de CU11 |
| Lógica (`logica`) | `GestorEstadisticasGlobalesCliente`. Usa `ResultadoEstadisticas`, `MensajesEstadisticas` y `FormatosEstadisticas` de CU11 |
| Servicio de red (`servicio`) | `ServicioEstadisticasGlobales` (interfaz), `ServicioEstadisticasGlobalesSocket` y `ServicioEstadisticasGlobalesEnMemoria`. La fábrica es un método nuevo, `crearGlobales`, de `FabricaServicioEstadisticas` |

- El servicio por sockets delega el envío en `ServicioEstadisticasSocket` (composición, sin herencia), y el de memoria reutiliza los datos de ejemplo de CU11 y añade los del uso por médico.
- Una sola pantalla con una lista para elegir la estadística, como CU11.
- Mientras no exista CU23 (Autenticarse), el rol de administrador se indica con `-Dradiodiagnostico.rol=administrador`, que abre una ventana con la pestaña «Estadísticas globales (CU21)». CU18 definirá más adelante los roles y permisos definitivos.

### Alternativas consideradas

Reutilizar la pantalla de CU11 con un modo global. Se descarta porque obligaría a cambiar su gestor y sus pruebas, que son de otro caso de uso, y a mezclar dos roles en una clase.

### Justificación

La estructura repite las de CU11 (DEC-132) y CU16 (DEC-128). Las dos implementaciones del servicio son intercambiables (sustitución de Liskov) y el gestor solo depende de la interfaz (inversión de dependencias).

### Estado

✅ Aprobada

---

## DEC-137: Alcance de CU04 «Registrar incidencias y encuestas»

**Fecha:** 13/12/2026

### Decisión

CU04 (RF04) deja al paciente hacer tres cosas, cada una con su flujo:

1. Ver las pruebas que ya se ha hecho y si ya ha enviado la encuesta de cada una (6.1).
2. Registrar una **incidencia** sobre el servicio: categoría, descripción y, si quiere, la prueba a la que se refiere (6.2).
3. Enviar la **encuesta de satisfacción** de una prueba realizada (6.3).

Queda fuera de CU04: modificar o borrar lo ya enviado, que el personal consulte o gestione las incidencias y las encuestas (no hay un caso de uso que lo pida), enviar notificaciones al registrarlas y las estadísticas de satisfacción.

El paciente se identifica con su DNI/NIE mientras no exista CU23, como en CU03 (DEC-099). Se considera «prueba valorable» una prueba del propio paciente en estado `REALIZADA`.

### Alternativas consideradas

- Pedir la encuesta de forma automática al terminar la prueba (la dispararía CU10). Se descarta porque obligaría a cambiar CU10, que es de otro compañero (DEC-052), y porque el enunciado habla de que el paciente «cumplimenta» la encuesta, no de que se le envíe.
- Unir incidencias y encuestas en una sola tabla. Se descarta porque tienen datos y reglas distintas (la encuesta es única por prueba y tiene valoraciones; la incidencia no).

### Justificación

El enunciado solo dice que el paciente puede registrar incidencias del servicio y cumplimentar encuestas sobre la atención y las pruebas. Limitarse a eso evita programar de más y no toca el código de otros casos de uso.

### Estado

✅ Aprobada

---

## DEC-138: Modelo y validación de incidencias y encuestas

**Fecha:** 13/12/2026

### Decisión

En `comun` se crean `CategoriaIncidencia`, `IncidenciaPaciente`, `EncuestaSatisfaccion`, `PruebaValorable` y `ValidadorOpinion`.

| Dato | Regla |
|---|---|
| DNI/NIE | Obligatorio y válido (se usa `ValidadorPaciente`) |
| Categoría | Obligatoria: `ATENCION`, `ESPERA`, `INSTALACIONES`, `ADMINISTRATIVA` u `OTRA` |
| Descripción | Obligatoria, de 1 a 500 caracteres una vez quitados los espacios de los extremos |
| Prueba de la incidencia | Opcional. Si se indica, tiene que ser una prueba realizada del paciente |
| Trato, espera, instalaciones | Obligatorias, un entero de 1 a 5 cada una |
| Comentario | Opcional, hasta 500 caracteres |

Se llaman `IncidenciaPaciente` y `incidencia_paciente` (y no `Incidencia`) porque CU10 ya tiene una `Incidencia` y una tabla `incidencia`, que son las anotaciones técnicas del médico durante la prueba.

El cliente y el servidor usan el mismo `ValidadorOpinion`. El orden de validación es: campos, paciente, prueba y, por último, que no haya ya una encuesta.

### Alternativas consideradas

- Una sola nota de satisfacción de 1 a 5. Se descarta porque no distingue qué ha ido mal; tres aspectos (trato, espera, instalaciones) son los que cubre el enunciado («atención recibida y pruebas realizadas») sin hacerla larga.
- Reutilizar `Incidencia` de CU10 con un tipo nuevo. Se descarta porque está ligada a una prueba obligatoria y a un médico.

### Justificación

Las reglas de longitud y de rango son sencillas, se pueden probar con valores límite y no dependen de ningún dato de otro caso de uso. Validar primero los campos evita el problema que se encontró en CU03 (NC-CU03-01), donde un dato mal escrito daba un error de otra cosa.

### Estado

✅ Aprobada

---

## DEC-139: Servicio y reglas del servidor de CU04

**Fecha:** 13/12/2026

### Decisión

El servidor tiene el paquete `opiniones` con `IOpinionService`, `OpinionService`, `OpinionDAO` y `OpinionException`. `OpinionService` recibe el DAO, la comprobación del paciente de CU12 (`ComprobacionPaciente`, DEC-064) y un `Clock`.

- Un paciente que no existe da `PACIENTE_NO_ENCONTRADO` y uno de baja `PACIENTE_DE_BAJA`.
- Una prueba que no existe, que no está realizada o que es de otro paciente da el mismo error, `PRUEBA_NO_ENCONTRADA`, para no dar pistas sobre pruebas ajenas (DEC-102).
- Una segunda encuesta de la misma prueba da el código nuevo `ENCUESTA_YA_EXISTE`.
- La fecha y hora de registro la pone el servidor (con el `Clock`), nunca el cliente.
- Para saber qué pruebas son del paciente solo se **leen** las tablas `prueba`, `solicitud` y `tipo_prueba`; CU04 no cambia ninguna tabla ni clase de otros casos de uso.

### Alternativas consideradas

Preguntar a CU10 por las pruebas mediante su servicio en lugar de leer la tabla. Se descarta porque su servicio está pensado para el médico y exigiría cambiarlo; CU03 ya hace una lectura parecida (DEC-100).

### Justificación

Es el mismo patrón que CU03, que ya está aprobado y probado. El `Clock` permite probar la fecha de registro sin esperas.

### Estado

✅ Aprobada

---

## DEC-140: Operaciones del protocolo de sockets para CU04

**Fecha:** 13/12/2026

### Decisión

Se añaden tres operaciones, con el formato de DEC-057. Todas llevan el DNI/NIE como primer campo.

| Operación | Petición | Respuesta |
|---|---|---|
| Listar pruebas | `LISTAR_PRUEBAS_VALORABLES;dni` | `OK;n;(idPrueba;tipoPrueba;fechaHora;valorada)*n` |
| Registrar incidencia | `REGISTRAR_INCIDENCIA;dni;categoria;idPrueba;descripcion` | `OK;id;categoria;idPrueba;descripcion;fechaHora` |
| Registrar encuesta | `REGISTRAR_ENCUESTA;dni;idPrueba;trato;espera;instalaciones;comentario` | `OK;id;idPrueba;trato;espera;instalaciones;comentario;fechaHora` |

- `idPrueba` va vacío en una incidencia que no se refiere a ninguna prueba.
- Las fechas de las pruebas van como `aaaa-MM-ddTHH:mm` y la de registro como `aaaa-MM-ddTHH:mm:ss`. `valorada` es `true` o `false`.
- Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo, `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA`, `PRUEBA_NO_ENCONTRADA` y `ENCUESTA_YA_EXISTE`. Un número de argumentos incorrecto da `PETICION_NO_VALIDA`.
- Un número que no se puede leer (por ejemplo, una valoración «abc») da `CAMPO_NO_VALIDO` con el campo; uno vacío llega al servicio como «no indicado» y da `CAMPO_OBLIGATORIO`.

### Alternativas consideradas

Dos operaciones de lectura (pruebas y encuestas ya enviadas). Se descarta porque el indicador `valorada` ya dice lo que la pantalla necesita.

### Justificación

Mantiene el protocolo mínimo y con la misma forma que el de CU03 (DEC-101).

### Estado

✅ Aprobada

---

## DEC-141: Tablas de CU04

**Fecha:** 13/12/2026

### Decisión

Se añaden al esquema dos tablas en una sección de CU04:

- `incidencia_paciente`: `id`, `dni_paciente`, `categoria` (con `CHECK`), `id_prueba` (puede ser nula), `descripcion` (500), `fecha_hora`, con un índice por paciente y fecha.
- `encuesta_satisfaccion`: `id`, `dni_paciente`, `id_prueba` con `UNIQUE`, `trato`, `espera` e `instalaciones` (con `CHECK` de 1 a 5), `comentario` (500, puede ser nulo), `fecha_hora`.

No llevan claves ajenas a las tablas de otros casos de uso, como `notificacion` y `prueba` (DEC-093): el servidor comprueba antes que el paciente y la prueba existen. El `UNIQUE` de `id_prueba` es lo que garantiza una sola encuesta por prueba aunque dos envíos coincidan; en ese caso el DAO traduce el error de integridad (SQLState `23…`) a `ENCUESTA_YA_EXISTE`.

### Alternativas consideradas

Comprobar solo en el servicio si ya hay una encuesta. Se descarta porque dos peticiones a la vez podrían pasar las dos la comprobación.

### Justificación

Es el mismo criterio que se usó para evitar duplicados en CU02 y CU22, y funciona igual en MySQL y en H2 (modo MySQL).

### Estado

✅ Aprobada

---

## DEC-142: Estructura del cliente de CU04

**Fecha:** 13/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaOpinion` (+ FXML) y `TareaOpinion`. Sin lógica |
| Lógica (`logica`) | `GestorOpinionCliente`, `ResultadoOpinion`, `MensajesOpinion` y `FormatosOpinion` |
| Servicio de red (`servicio`) | `ServicioOpinion` (interfaz), `ServicioOpinionSocket`, `ServicioOpinionEnMemoria`, `FabricaServicioOpinion` y `ExcepcionServicioOpinion` |

- Una sola pantalla: arriba el DNI/NIE y la tabla de pruebas; debajo, a la izquierda, el formulario de la incidencia y, a la derecha, el de la encuesta de la prueba seleccionada. La encuesta solo se puede enviar si la prueba seleccionada todavía no está valorada.
- Es la pestaña «Incidencias y encuestas (CU04)» de la ventana del paciente; también se abre con `-Dradiodiagnostico.pantalla=incidencias`.
- El DNI/NIE se toma de `-Dradiodiagnostico.paciente` o se escribe en la pantalla (DEC-099).
- Tras enviar una encuesta se recarga la tabla sin cambiar el mensaje de confirmación (el fallo de la barra de estado de CU22, #167, no se repite).

### Alternativas consideradas

Dos pestañas, una para incidencias y otra para encuestas. Se descarta porque ambas necesitan la misma lista de pruebas y la misma identificación.

### Justificación

Repite la estructura de CU03 (DEC-059, DEC-101) y mantiene la lógica en el gestor, que es lo único que cuenta para la cobertura (DEC-060).

### Estado

✅ Aprobada

---

## DEC-143: Servicio de consulta de seguimientos de solo lectura (CU05)

**Fecha:** 13/12/2026

### Decisión

CU05 tiene su propio servicio en el paquete `servidor.seguimientos`: `IConsultaSeguimientosService`, `ConsultaSeguimientosService` y `ConsultaSeguimientosException`. Expone `listar(dni)` y `obtener(dni, idSeguimiento)` y no crea ni modifica ninguna entidad.

- Para el listado reutiliza `ISeguimientoService.listarSeguimientosPaciente(dni)` de CU07, sin modificar su código.
- Comprueba el paciente con `IPacienteService.comprobar(dni)` de CU12 y traduce los recursos con `ICitaService.listarRecursos()` de CU13.
- El detalle filtra por el DNI consultado y devuelve `SEGUIMIENTO_NO_ENCONTRADO` si el seguimiento no existe o es de otro paciente.
- El acceso a datos se hace con `IConsultaSeguimientosDAO` / `ConsultaSeguimientosDAO`, que solo ejecutan `SELECT` sobre `ciclo_seguimiento`, `solicitud`, `cita`, `prueba` y `tipo_prueba`.

### Alternativas consideradas

Añadir las operaciones al `ISeguimientoService` de CU07. Se descarta porque obligaría a cambiar un caso de uso ya cerrado y a mezclar la consulta del médico con la del paciente (DEC-095 y DEC-100).

### Justificación

Sigue el mismo patrón de consulta de solo lectura que CU03 y CU11, reutiliza el modelo de CU07 sin acoplarse a su DAO y mantiene separadas las responsabilidades del médico y del paciente.

### Estado

✅ Aprobada

---

## DEC-144: Operaciones del protocolo de sockets para CU05

**Fecha:** 13/12/2026

### Decisión

Se añaden dos operaciones en `ProtocoloConsultaSeguimientos` (módulo `comun`), con el formato y el escape de `Protocolo` (DEC-057). Las atiende `OperacionesConsultaSeguimientos` en `servidor.red` y se registran en `ManejadorPeticiones` como las demás.

| Operación | Petición | Respuesta |
|---|---|---|
| Listar | `CONSULTAR_SEGUIMIENTOS_PACIENTE;dni` | `OK;n;<seguimiento>*n` |
| Detalle | `OBTENER_SEGUIMIENTO_PACIENTE;dni;idSeguimiento` | `OK;<seguimiento>;n;<revision>*n` |

- `<seguimiento>` tiene 21 campos: `id`, `tipoPrueba`, `prioridad`, `intervaloPeriodicidad`, `unidadPeriodicidad`, `fechaPrimeraRevision`, `fechaProximaRevisionMostrada`, `fechaFin`, `maxRevisiones`, `revisionesGeneradas`, `estado`, `motivoFinalizacion`, `fechaFinalizacion`, `fechaUltimaRealizacion`, `estadoRevision`, `idCitaProximaRevision`, `inicioCitaProximaRevision`, `idRecursoCitaProximaRevision`, `recursoCitaProximaRevision`, `indicacionClinica` y `justificacion`.
- `<revision>` tiene 9 campos: `numeroCiclo`, `fechaPrevista`, `idSolicitud`, `estadoSolicitud`, `idCita`, `inicioCita`, `estadoCita`, `idRecurso` y `recurso`.
- Las fechas son `aaaa-mm-dd` y las fechas y horas `aaaa-mm-ddThh:mm`. Los campos opcionales van vacíos.
- La respuesta no incluye el DNI del paciente (RN-11).
- Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo, `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA`, `SEGUIMIENTO_NO_ENCONTRADO`, `PETICION_NO_VALIDA` y `ERROR_INTERNO`. No se añaden códigos nuevos.

### Alternativas consideradas

Ampliar `ProtocoloSeguimientos` de CU07. Se descarta porque cambiaría el contrato de un caso de uso ya cerrado y obligaría a distinguir en él entre médico y paciente.

### Justificación

Mantiene el protocolo de CU05 aislado y con la misma forma que los protocolos de CU03 (DEC-101) y CU11 (DEC-131).

### Estado

✅ Aprobada

---

## DEC-145: Semántica de la próxima revisión, última realización y pendiente de cita

**Fecha:** 13/12/2026

### Decisión

Para CU05, la **revisión vigente** de un seguimiento es la del ciclo de mayor `numeroCiclo` cuya solicitud no esté `REALIZADA` ni `CANCELADA`.

- Si existe revisión vigente, la fecha de próxima revisión que se muestra es su `fechaPrevista`. Si su solicitud tiene una cita `PROGRAMADA`, el estado es `CON_CITA`; si no la tiene y la fecha ya pasó, `PENDIENTE_DE_CITA`; si no la tiene y la fecha aún no ha llegado, `SIN_CITA`.
- Si no existe revisión vigente y el seguimiento está `ACTIVO`, se muestra `fechaProximaRevision` de CU07 con el estado `NO_GENERADA`.
- Si el seguimiento está `FINALIZADO`, el estado es `FINALIZADO` y no se muestra una próxima revisión pendiente.
- La **última realización** es `MAX(prueba.fecha_hora_realizacion)` de las pruebas de los ciclos del seguimiento con `estado = 'REALIZADA'`. No se usa la fecha programada de la cita.
- El listado ordena primero los `ACTIVO` por la fecha de su revisión vigente (o `fechaProximaRevision` si no la hay) y después los `FINALIZADO` por `fechaFinalizacion` más reciente.

Esta interpretación evita que una revisión ya generada y pendiente de cita quede oculta cuando CU07 avanza `fechaProximaRevision` a la siguiente. Antes de implementar, hay que alinear RN-06, R15 y R19 de la ficha de CU05 con esta semántica.

### Alternativas consideradas

Usar literalmente `fechaProximaRevision` de CU07. Se descarta porque, cuando CU07 genera un ciclo, avanza esa fecha a la siguiente revisión y la revisión que está pendiente de cita dejaría de mostrarse.

Usar la fecha programada de la cita como última realización. Se descarta porque la realización efectiva la registra CU10 en `prueba.fecha_hora_realizacion`.

### Justificación

Es la interpretación que hace útil el estado «pendiente de cita» y la que conserva la última realización real sin recalcular datos que pertenecen a CU07 y CU10.

### Estado

✅ Aprobada

---

## DEC-146: Estructura del cliente de CU05

**Fecha:** 13/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaMisSeguimientos` (+ FXML) y `TareaConsultaSeguimientos`. Sin lógica |
| Lógica (`logica`) | `GestorConsultaSeguimientosCliente`, `ResultadoConsultaSeguimientos`, `MensajesConsultaSeguimientos` y `FormatosConsultaSeguimientos` |
| Servicio de red (`servicio`) | `IServicioConsultaSeguimientos`, `ServicioConsultaSeguimientosSocket`, `ServicioConsultaSeguimientosEnMemoria`, `FabricaServicioConsultaSeguimientos` y `ExcepcionServicioConsultaSeguimientos` |

- Es la pestaña «Mis seguimientos (CU05)» de la ventana del paciente. También se abre con `-Dradiodiagnostico.pantalla=mis-seguimientos`.
- El DNI/NIE se toma de `-Dradiodiagnostico.paciente` o se escribe en la pantalla (DEC-099).
- La pantalla muestra el listado y, al seleccionar un seguimiento, su detalle y las revisiones generadas. No ofrece acciones de modificación.
- La lógica se concentra en `GestorConsultaSeguimientosCliente`, que es lo único que se prueba con JUnit; la cobertura excluye el paquete `presentacion` (DEC-060).
- El cliente nunca accede a la base de datos: todo pasa por sockets (DEC-039).

### Alternativas consideradas

Añadir la pestaña a la ventana del médico. Se descarta porque CU05 es una consulta del paciente y el DNI identifica al paciente, no al médico.

### Justificación

Repite la estructura de CU03 y CU04 y mantiene la pantalla sin lógica, con el DNI como identificación provisional hasta CU23.

### Estado

✅ Aprobada

---

## DEC-147: Alcance de CU17 «Configurar parámetros del sistema»

**Fecha:** 14/12/2026

### Decisión

RF17 enumera cinco grupos de parámetros (tipos de prueba, protocolos, horarios, políticas de citación y prioridades). CU17 configura dos de ellos:

- **Tipos de prueba y su protocolo.** El administrador da de alta, modifica, activa y desactiva tipos de prueba. El «protocolo» de un tipo es lo que ya describe la tabla `tipo_prueba`: duración, preparación que debe seguir el paciente, si lleva contraste y si necesita consentimiento informado.
- **Horario general del centro.** Los tramos de apertura de cada día de la semana.

CU17 solo **guarda y sirve** estos datos. No se cambia el código ni las pruebas de ningún otro caso de uso (DEC-052): CU06, CU13 y CU14 ya leen `tipo_prueba`, así que ven los cambios sin tocar nada; el horario lo podrán consultar con `OBTENER_HORARIO`, pero CU13 sigue con el horario provisional de DEC-044 hasta que su responsable lo adopte.

Quedan fuera, y se anotan como cuestión abierta: las antelaciones de los avisos de CU02 (hoy constantes), los plazos objetivo por prioridad de la lista de espera de CU15 y cualquier otra política de citación.

### Alternativas consideradas

- Incluir también las antelaciones de los avisos. Se descarta porque obligaría a cambiar `NotificacionService` y sus pruebas, que son de otro caso de uso.
- Un almacén genérico de pares clave-valor. Se descarta porque el plan estima unos cinco parámetros y cada uno tiene reglas propias (por ejemplo, que los tramos no se solapen).

### Justificación

El plan (It19) pide unos cinco parámetros a unas dos horas cada uno y dice que CU17 es la base de citas, listas de espera y pruebas. Se eligen los dos que esos casos de uso ya necesitan hoy y que no obligan a modificar a nadie.

### Estado

⏳ Pendiente de aprobación

---

## DEC-148: Modelo y validación de los parámetros

**Fecha:** 14/12/2026

### Decisión

El módulo `comun` añade `TramoHorario` (día, apertura y cierre), `ValidadorTipoPrueba`, `ValidadorHorario` y `ProtocoloConfiguracion`. El tipo de prueba reutiliza el `TipoPrueba` que ya existe.

Reglas del tipo de prueba:

- **Nombre:** obligatorio, de 1 a 100 caracteres sin contar los espacios de los extremos.
- **Duración:** número entero de minutos, de 5 a 480 y múltiplo de 5.
- **Preparación:** opcional, hasta 500 caracteres.
- **Contraste y consentimiento:** sí o no. Los marca el administrador.

Reglas del horario de un día:

- El día va de 1 (lunes) a 7 (domingo).
- Hasta 4 tramos por día. Cada tramo se escribe `HH:mm`, en múltiplos de 5 minutos, y la apertura es anterior al cierre.
- Los tramos de un mismo día no se solapan. Dos tramos que solo se tocan (uno cierra a las 14:00 y otro abre a las 14:00) son válidos.
- Un día sin tramos es un día cerrado.

Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo (`nombre`, `duracionMinutos`, `preparacion`, `dia`, `tramos`) y, nuevos, `TIPO_PRUEBA_DUPLICADO` y `HORARIO_SOLAPADO`. Se reutiliza `TIPO_PRUEBA_NO_ENCONTRADO` de CU06.

### Alternativas consideradas

- Permitir duraciones de cualquier número de minutos. Se descarta porque las agendas de CU14 y las citas de CU13 trabajan con tramos que, en la práctica, son múltiplos de 5.
- Considerar solapados los tramos que se tocan. Se descarta porque los dos tramos no se pisan y obligaría a rechazar un horario correcto.

### Justificación

Los límites de 100 y 500 caracteres son los de las columnas de `tipo_prueba`. Las reglas viven en `comun` para que cliente y servidor apliquen las mismas (patrón de CU03 y CU04).

### Estado

⏳ Pendiente de aprobación

---

## DEC-149: Servicio y reglas de CU17

**Fecha:** 14/12/2026

### Decisión

Un servicio, `IConfiguracionService`, con seis operaciones: listar los tipos de prueba (todos, activos o no), crear, modificar, cambiar el estado, obtener el horario y guardar el horario de un día. Reglas:

- **Orden de validación:** primero los campos, después las reglas de negocio (que el tipo exista, que el nombre no esté repetido). Un dato mal escrito nunca da un error de otra cosa.
- **El nombre es único** sin distinguir mayúsculas ni minúsculas; modificar un tipo sin cambiar su nombre es válido. La restricción `UNIQUE` de la base de datos evita el duplicado si dos peticiones coinciden y se traduce a `TIPO_PRUEBA_DUPLICADO`.
- **Los tipos no se borran**: solo se desactivan, para no dejar solicitudes ni citas sin su tipo. Activar uno que ya está activo (o desactivar uno inactivo) no es un error y deja el tipo como estaba.
- **Los cambios no son retroactivos.** Modificar o desactivar un tipo no cambia las solicitudes, citas ni pruebas que ya existen; solo afecta a lo que se haga a partir de entonces.
- **Guardar el horario de un día sustituye todos sus tramos** en una sola transacción: o se guardan todos o no se cambia nada. Guardar un día con cero tramos lo cierra.
- Las operaciones de CU17 no comprueban quién las pide: el rol de administrador es provisional (DEC-136) hasta que existan CU23 y CU18.

### Alternativas consideradas

- Añadir y quitar tramos de uno en uno. Se descarta porque la pantalla trabaja con el día completo y la comprobación de solapes sería más complicada.
- Borrar los tipos que no se usan. Se descarta porque exigiría consultar las tablas de otros casos de uso.

### Justificación

Es el mismo criterio de CU14 (franjas sin solape comprobadas dentro de una transacción) y de CU06 (el catálogo se desactiva, no se borra).

### Estado

⏳ Pendiente de aprobación

---

## DEC-150: Operaciones del protocolo de sockets para CU17

**Fecha:** 14/12/2026

### Decisión

Seis operaciones, con el formato de DEC-057. Un tipo de prueba viaja como `id;nombre;duracionMinutos;preparacion;requiereContraste;requiereConsentimiento;activo` (siete campos) y un tramo como `dia;apertura;cierre`. La lista de tipos se llama `LISTAR_TODOS_TIPOS_PRUEBA` porque `LISTAR_TIPOS_PRUEBA` ya es de CU13 (DEC-065) y devuelve solo tres campos.

| Operación | Petición | Respuesta |
|---|---|---|
| Listar tipos | `LISTAR_TODOS_TIPOS_PRUEBA` | `OK;n;(tipo)*n`, ordenados por nombre |
| Crear tipo | `CREAR_TIPO_PRUEBA;nombre;duracion;preparacion;contraste;consentimiento` | `OK;tipo` (activo) |
| Modificar tipo | `MODIFICAR_TIPO_PRUEBA;id;nombre;duracion;preparacion;contraste;consentimiento` | `OK;tipo` |
| Cambiar estado | `CAMBIAR_ESTADO_TIPO_PRUEBA;id;activo` | `OK;tipo` |
| Obtener horario | `OBTENER_HORARIO` | `OK;n;(tramo)*n`, por día y hora de apertura |
| Guardar horario de un día | `GUARDAR_HORARIO_DIA;dia;n;(apertura;cierre)*n` | `OK;n;(tramo)*n` (el horario completo ya guardado) |

- `contraste`, `consentimiento` y `activo` son `true` o `false`; la hora es `HH:mm`.
- Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo, `TIPO_PRUEBA_NO_ENCONTRADO`, `TIPO_PRUEBA_DUPLICADO` y `HORARIO_SOLAPADO`. Un número de argumentos incorrecto da `PETICION_NO_VALIDA`.
- Un número que no se puede leer da `CAMPO_NO_VALIDO` con el campo; uno vacío llega al servicio como «no indicado» y da `CAMPO_OBLIGATORIO`. Un valor que no es `true` ni `false` en `contraste`, `consentimiento` o `activo` da `CAMPO_NO_VALIDO`.

### Alternativas consideradas

Devolver solo el día guardado en `GUARDAR_HORARIO_DIA`. Se descarta porque la pantalla necesita el horario completo y se ahorra una petición.

### Justificación

Mantiene el protocolo mínimo y con la misma forma que el de CU04 (DEC-140). `OBTENER_HORARIO` es la forma en que el resto de casos de uso podrá leer el horario sin conocer la tabla.

### Estado

⏳ Pendiente de aprobación

---

## DEC-151: Tablas de CU17

**Fecha:** 14/12/2026

### Decisión

Los tipos de prueba siguen en `tipo_prueba` sin cambios (DEC-081). Se añade una tabla, `horario_centro`, con `id`, `dia_semana` (1 a 7, con `CHECK`), `apertura` y `cierre` (`TIME`, con `CHECK` de que la apertura es anterior al cierre) y `UNIQUE (dia_semana, apertura)`.

Los datos de ejemplo (`02_datos.sql`) cargan de lunes a viernes de 08:00 a 20:00, el mismo horario provisional de DEC-044, para que el comportamiento del centro no cambie hasta que alguien lo modifique.

### Alternativas consideradas

Una fila por día con las horas en un texto. Se descarta porque la base de datos no podría comprobar los tramos y sería más difícil consultarlos desde otros casos de uso.

### Justificación

Es el criterio de DEC-141: las restricciones de la base de datos son la última defensa y funcionan igual en MySQL y en H2 (modo MySQL).

### Estado

⏳ Pendiente de aprobación

---

## DEC-152: Estructura del cliente de CU17

**Fecha:** 14/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaConfiguracion` (+ FXML) y `TareaConfiguracion`. Sin lógica |
| Lógica (`logica`) | `GestorConfiguracionCliente`, `ResultadoConfiguracion`, `MensajesConfiguracion` y `FormatosConfiguracion` |
| Servicio de red (`servicio`) | `ServicioConfiguracion` (interfaz), `ServicioConfiguracionSocket`, `ServicioConfiguracionEnMemoria`, `FabricaServicioConfiguracion` y `ExcepcionServicioConfiguracion` |

- Una pantalla con dos pestañas internas: «Tipos de prueba» (tabla y formulario de alta y modificación, con botón para activar o desactivar) y «Horario del centro» (siete filas, una por día; el día seleccionado se edita escribiendo sus tramos como `08:00-14:00, 16:00-20:00`, y vacío significa cerrado).
- Es la pestaña «Configuración (CU17)» de la ventana del administrador, junto a «Estadísticas globales (CU21)»; también se abre con `-Dradiodiagnostico.pantalla=configuracion`.
- Los cambios se envían al pulsar «Guardar»; hasta entonces no se toca nada en el servidor.

### Alternativas consideradas

Dos pantallas independientes. Se descarta porque son dos partes de la misma configuración y comparten el servicio y el gestor.

### Justificación

Repite la estructura de CU04 (DEC-142) y CU21 (DEC-136) y mantiene la lógica en el gestor, que es lo único que cuenta para la cobertura (DEC-060).

### Estado

⏳ Pendiente de aprobación

---

## DEC-153: Alcance de CU20 «Integrar sistemas hospitalarios» y modelo de los sistemas externos

**Fecha:** 14/12/2026

### Decisión

RF20 dice que el administrador podrá «integrar otros sistemas hospitalarios», y la especificación de requisitos nombra tres: la historia clínica electrónica (HCE), la admisión y el RIS/PACS, que «se simulan mediante interfaces». CU20 implementa el **punto de integración genérico** que pide el plan (It22):

- El administrador **da de alta, modifica, activa y desactiva** los sistemas externos con los que se integra el sistema.
- El administrador **prueba la conexión** con cada uno, a través del adaptador de su tipo (DEC-155). El sistema guarda el resultado y la fecha de la última prueba.

El módulo `comun` añade:

- `TipoSistemaExterno`: `HCE` (HL7 FHIR; esquemas `https` y `http`), `ADMISION` (HL7 v2 ADT; `mllp`, `https` y `http`) y `RIS_PACS` (DICOM; `dicom`, `https` y `http`).
- `EstadoConexion`: `SIN_PROBAR`, `CORRECTA` y `FALLIDA`.
- `SistemaExterno` (id, nombre, tipo, dirección, activo, estado de la conexión y fecha de la última prueba) y `PruebaConexion` (el sistema y el mensaje del sistema externo).
- `ValidadorSistemaExterno`, con estas reglas: nombre obligatorio de 1 a 100 caracteres; tipo obligatorio; dirección obligatoria, de hasta 255 caracteres, sin espacios, con la forma `esquema://servidor[:puerto][/ruta]` y con un esquema que admita el tipo.

Quedan fuera, y se anotan como cuestión abierta: el intercambio real de datos (enviar los informes de CU09 a la HCE, importar pacientes de admisión en CU12, guardar las imágenes de CU10 en un PACS con DICOM) y el servicio real de notificaciones que espera CU02 (DEC-104). Cada uno sería un adaptador nuevo sobre esta base.

### Alternativas consideradas

- Implementar ya el envío de informes a la HCE y la importación de pacientes. Se descarta porque obliga a modificar CU09 y CU12, que son de otros integrantes (DEC-052), y el plan dice que solo se implementa el punto de integración genérico.
- Un campo de texto libre para el tipo. Se descarta porque cada tipo tiene un estándar y unos esquemas de dirección propios, y su adaptador.

### Justificación

El plan (It22) da R y A altos por la incertidumbre de los sistemas externos, D para un adaptador desacoplado e I baja porque solo se implementa el punto genérico, con pruebas contra un sistema simulado. Las reglas viven en `comun` para que cliente y servidor apliquen las mismas (patrón de CU04 y CU17).

### Estado

⏳ Pendiente de aprobación

---

## DEC-154: Servicio y reglas de CU20

**Fecha:** 14/12/2026

### Decisión

Un servicio, `IIntegracionService`, con cinco operaciones: listar los sistemas (activos o no), crear, modificar, cambiar el estado y probar la conexión. Reglas:

- **Orden de validación:** primero los campos, después las reglas que dependen de la base de datos (que el sistema exista, que el nombre no esté repetido, que esté activo para probarlo).
- **RN-02. Nombre único** sin distinguir mayúsculas. Error `SISTEMA_EXTERNO_DUPLICADO`.
- **RN-03. Los sistemas no se borran**, se desactivan. Un sistema desactivado no se usa ni se puede probar.
- **RN-04.** Si al modificar cambian el tipo o la dirección, el sistema vuelve a `SIN_PROBAR`: la prueba anterior era de otro destino.
- **RN-05.** Solo se prueba un sistema activo (`SISTEMA_EXTERNO_INACTIVO`). La prueba guarda el resultado y la fecha y hora, truncada a minutos.
- **RN-06.** Que el sistema externo no responda no es un error de la operación: la prueba queda `FALLIDA` con el motivo. Si no hay adaptador para el tipo, o el adaptador lanza una excepción o no devuelve nada, también queda `FALLIDA`. Un sistema externo nunca deja al servidor sin responder.

Códigos de error nuevos: `SISTEMA_EXTERNO_NO_ENCONTRADO`, `SISTEMA_EXTERNO_DUPLICADO` y `SISTEMA_EXTERNO_INACTIVO`. Para los campos se usan `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo (`idSistema`, `nombre`, `tipo`, `direccion`, `activo`).

### Alternativas consideradas

- Responder con un error cuando el sistema externo no responde. Se descarta porque la prueba se ha hecho bien y su resultado (fallida) es justo lo que quiere saber el administrador, y además se guarda.
- Permitir probar sistemas desactivados. Se descarta porque desactivar significa que el sistema no se usa.

### Justificación

Es el mismo esquema de CU17 (DEC-149): validar antes de tocar la base de datos, nombre único y desactivar en lugar de borrar.

### Estado

⏳ Pendiente de aprobación

---

## DEC-155: Adaptadores de los sistemas externos y sistema externo simulado

**Fecha:** 14/12/2026

### Decisión

Se aplica el patrón **Adaptador**:

- `IAdaptadorSistemaExterno` (servidor, paquete `integracion`): `tipo()` y `comprobarConexion(direccion)`, que devuelve una `RespuestaAdaptador` (correcta o no, y el detalle).
- `RegistroAdaptadores`: guarda un adaptador por tipo. `IntegracionService` solo conoce la interfaz y el registro.
- `AdaptadorSimulado`: el sistema externo simulado. No abre ninguna conexión de red. Responde bien a cualquier dirección salvo a los servidores del dominio reservado `.invalid` (RFC 6761), que nunca existen y sirven para probar a propósito una conexión que falla.

`Servidor.crear` registra un `AdaptadorSimulado` para cada tipo. Integrar un sistema real es escribir otra clase que implemente `IAdaptadorSistemaExterno` y registrarla en lugar del simulado, sin tocar el servicio, el protocolo ni el cliente (principio abierto/cerrado).

### Alternativas consideradas

- Conectar de verdad por TCP con la dirección. Se descarta porque no hay ningún sistema externo real disponible, las pruebas dependerían de la red y el plan pide un sistema simulado.
- Que el simulador falle al azar. Se descarta porque las pruebas no serían repetibles.

### Justificación

Es lo que pide el plan (It22, D: «interfaz de integración desacoplada (adaptador) para no atar el sistema a un proveedor concreto») y lo mismo que se hizo con el servicio de notificaciones de CU02 (DEC-104).

### Estado

⏳ Pendiente de aprobación

---

## DEC-156: Operaciones del protocolo de sockets para CU20

**Fecha:** 14/12/2026

### Decisión

Cinco operaciones, con el formato de DEC-057. Un sistema viaja como `id;nombre;tipo;direccion;activo;estadoConexion;ultimaPrueba` (siete campos; la fecha como `yyyy-MM-ddTHH:mm`, vacía si nunca se ha probado).

| Operación | Petición | Respuesta |
|---|---|---|
| Listar | `LISTAR_SISTEMAS_EXTERNOS` | `OK;n;(sistema)*n`, ordenados por nombre |
| Crear | `CREAR_SISTEMA_EXTERNO;nombre;tipo;direccion` | `OK;sistema` (activo y sin probar) |
| Modificar | `MODIFICAR_SISTEMA_EXTERNO;id;nombre;tipo;direccion` | `OK;sistema` |
| Cambiar estado | `CAMBIAR_ESTADO_SISTEMA_EXTERNO;id;activo` | `OK;sistema` |
| Probar conexión | `PROBAR_CONEXION_SISTEMA_EXTERNO;id` | `OK;sistema;mensaje` |

Los errores siguen DEC-057: `ERROR;<código>` o `ERROR;<código>;<campo>`. Un número de argumentos incorrecto responde `PETICION_NO_VALIDA`. El tipo viaja con su nombre (`HCE`, `ADMISION`, `RIS_PACS`); uno desconocido es `CAMPO_NO_VALIDO;tipo`.

### Alternativas consideradas

Devolver solo el resultado de la prueba, sin el sistema. Se descarta porque el cliente tendría que pedir otra vez la lista para ver la fecha de la última prueba.

### Justificación

Mantiene el protocolo mínimo y con la misma forma que CU04 (DEC-140) y CU17 (DEC-150). Las clases están en `ProtocoloIntegracion` (comun).

### Estado

⏳ Pendiente de aprobación

---

## DEC-157: Tabla de CU20

**Fecha:** 14/12/2026

### Decisión

Una tabla nueva, `sistema_externo`, en `01_esquema.sql`:

| Columna | Tipo | Notas |
|---|---|---|
| `id` | `INT AUTO_INCREMENT` | Clave primaria |
| `nombre` | `VARCHAR(100) NOT NULL` | `UNIQUE` |
| `tipo` | `VARCHAR(20) NOT NULL` | `CHECK` en `HCE`, `ADMISION`, `RIS_PACS` |
| `direccion` | `VARCHAR(255) NOT NULL` | |
| `activo` | `BOOLEAN NOT NULL DEFAULT TRUE` | |
| `estado_conexion` | `VARCHAR(20) NOT NULL DEFAULT 'SIN_PROBAR'` | `CHECK` en `SIN_PROBAR`, `CORRECTA`, `FALLIDA` |
| `ultima_prueba` | `DATETIME NULL` | Nula si nunca se ha probado |

`02_datos.sql` añade cuatro sistemas de ejemplo con direcciones `.example` (RFC 2606): historia clínica, admisión, PACS y un «PACS antiguo» desactivado en un servidor `.invalid`, para ver una prueba fallida.

### Alternativas consideradas

Guardar un historial de todas las pruebas de conexión. Se descarta por ahora: el administrador solo necesita saber el último resultado, y el historial completo encaja mejor en la auditoría de CU19.

### Justificación

Es el criterio de DEC-141 y DEC-151: las restricciones de la base de datos son la última defensa y funcionan igual en MySQL y en H2 (modo MySQL).

### Estado

⏳ Pendiente de aprobación

---

## DEC-158: Estructura del cliente de CU20

**Fecha:** 14/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaIntegraciones` (+ FXML) y `TareaIntegracion`. Sin lógica |
| Lógica (`logica`) | `GestorIntegracionesCliente`, `ResultadoIntegracion`, `MensajesIntegracion` y `FormatosIntegracion` |
| Servicio de red (`servicio`) | `ServicioIntegracion` (interfaz), `ServicioIntegracionSocket`, `ServicioIntegracionEnMemoria`, `FabricaServicioIntegracion` y `ExcepcionServicioIntegracion` |

- Una pantalla con la tabla de sistemas (nombre, tipo con su estándar, dirección, estado, conexión y última prueba), los botones «Nuevo sistema», «Actualizar», «Activar»/«Desactivar» y «Probar conexión», y un formulario de alta y modificación (nombre, tipo en una lista y dirección).
- Es la pestaña «Sistemas externos (CU20)» de la ventana del administrador, junto a CU21 y CU17; también se abre con `-Dradiodiagnostico.pantalla=integraciones`. Mientras no exista CU18, el administrador entra con el rol provisional de DEC-136.
- Una prueba fallida se muestra en la barra de mensajes en rojo, pero no es un error de la operación.

### Alternativas consideradas

Ponerlo como una pestaña más dentro de la pantalla de configuración de CU17. Se descarta porque es otro caso de uso, con su propio responsable y sus pruebas.

### Justificación

Repite la estructura de CU17 (DEC-152) y CU21 (DEC-136) y mantiene la lógica en el gestor, que es lo único que cuenta para la cobertura (DEC-060).

### Estado

⏳ Pendiente de aprobación

---

## DEC-159: Unificación de las dos últimas releases en la entrega final (v1.0.0)

**Fecha:** 14/12/2026

### Decisión

Se unifican las dos últimas *releases* inicialmente previstas en el Plan de Gestión de la Configuración (`v0.4.0`: CU17 y CU18; y `v1.0.0`: CU19, CU20, CU23 y CU24) en una única *release* final **`v1.0.0` (entrega final)** que agrupa los seis casos de uso restantes: **CU17, CU18, CU19, CU20, CU23 y CU24**.

Con este cambio, el plan de liberaciones del proyecto queda estructurado en cuatro *releases*: `v0.1.0`, `v0.2.0`, `v0.3.0` (ya publicadas) y `v1.0.0` (entrega final).

### Alternativas consideradas

Mantener la *release* intermedia `v0.4.0` exclusivamente para CU17 y CU18 y publicar a continuación la `v1.0.0` para CU19, CU20, CU23 y CU24. Se descarta porque introduciría una liberación adicional de alcance muy reducido a pocos días de la entrega final.

### Justificación

Por falta de tiempo y para mejorar la eficiencia del equipo en la recta final del proyecto, prescindir de la liberación intermedia `v0.4.0` evita duplicar la sobrecarga operativa del proceso de *release* (rama `release/*`, pruebas conjuntas de integración, revisión de PR hacia `main` y `develop`, etiquetado y actualización de versiones) y permite concentrar los esfuerzos en completar y validar los seis casos de uso restantes de cara a la entrega final `v1.0.0`.

### Consecuencias

- Se elimina la versión `0.4.0` de la sección *Gestión de versiones* del Plan de Gestión de la Configuración (`docs/planificacion/Plan_de_Gestion_de_la_Configuracion.pdf`) y de la tabla de *releases* previstas en `docs/guias/Guia_rapida_versionado.md` (versión 2.2), incorporando CU17 y CU18 a la `Versión 1.0.0 (entrega final)`.
- Una vez integrados en `develop` los seis casos de uso pendientes (CU17, CU18, CU19, CU20, CU23 y CU24), se creará directamente la rama `release/1.0.0` y se publicará la etiqueta `v1.0.0` con el pom padre y los tres módulos en `1.0.0` (según DEC-098).

### Estado

✅ Aprobada

---

## DEC-160: Alcance y reglas de CU23 «Autenticarse»

**Fecha:** 14/12/2026

### Decisión

CU23 identifica a quien usa la aplicación con un **identificador** y una **contraseña**, y le abre una sesión con el rol que tiene en CU18. No crea ni cambia usuarios ni roles: son de CU18.

- El identificador es el que ya se usa de forma provisional: el `idMedico` (DEC-072), el DNI del paciente (DEC-099) y el `idUsuario` del personal administrativo (DEC-111). Tiene de 1 a 20 caracteres y la contraseña, de 1 a 128 [supuesto].
- Si el identificador no existe o la contraseña no coincide, se responde lo mismo, `CREDENCIALES_INCORRECTAS`, para no revelar qué usuarios existen.
- Tras **5 fallos seguidos** la cuenta se bloquea **15 minutos** [valores propuestos; son constantes del servicio]. Un acceso correcto pone a cero los fallos. Mientras la cuenta está bloqueada ni siquiera se comprueba la contraseña (`CUENTA_BLOQUEADA`).
- Si la contraseña es correcta pero el usuario está desactivado en CU18, se responde `CUENTA_DESACTIVADA`; así no se revela el estado de una cuenta a quien no conoce la contraseña.
- Sin sesión válida el servidor no atiende ninguna operación, salvo `PING`, `INICIAR_SESION` y `CERRAR_SESION` (`SESION_NO_VALIDA`).
- Queda fuera: caducidad de la sesión por inactividad, recuperar o cambiar contraseñas y cifrar la conexión (la contraseña viaja en claro porque el protocolo de sockets es texto, DEC-039).

### Alternativas consideradas

Bloquear la cuenta sin límite de tiempo hasta que la desbloquee un administrador. Se descarta porque obligaría a una operación de desbloqueo que RF23 no pide.

Responder «usuario no existe» y «contraseña incorrecta» por separado. Se descarta porque facilita adivinar identificadores.

### Justificación

Cubre RF23 con lo mínimo: entrar, rechazar y que sin sesión no se llegue a ningún dato clínico. Reutiliza los identificadores que ya llevan todas las peticiones.

### Estado

⏳ Pendiente de aprobación

---

## DEC-161: Almacenamiento seguro de las credenciales

**Fecha:** 14/12/2026

### Decisión

Las contraseñas nunca se guardan ni se devuelven en claro.

- Se guardan con **PBKDF2-HMAC-SHA256** (`javax.crypto`, sin librerías nuevas), **600 000 iteraciones** (valor recomendado por OWASP; es un parámetro del constructor para que las pruebas usen uno pequeño), sal de 16 bytes generada con `SecureRandom` por contraseña y hash de 256 bits, ambos en Base64.
- La comparación del hash es de tiempo constante (`MessageDigest.isEqual`). Si el identificador no existe se calcula igualmente un hash con una sal ficticia, para que el tiempo de respuesta no lo delate.
- Tabla nueva **`credencial`** (`id_usuario` clave primaria y ajena a `usuario`, `hash`, `sal`, `intentos_fallidos`, `bloqueado_hasta`), propia de CU23. CU23 solo lee `usuario` (CU18) y no añade columnas a su tabla.
- `CuentaAcceso`, el registro que lee el DAO, lleva el hash y se queda en el servidor: al cliente solo llega la `Sesion`.
- `02_datos.sql` incluye las contraseñas de ejemplo ya con hash y sal, para el entorno de desarrollo.

### Alternativas consideradas

Añadir `hash`, `sal` e intentos a la tabla `usuario`. Se descarta porque es de CU18 y habría que cambiar su modelo y sus pruebas.

SHA-256 con sal, sin iteraciones. Se descarta porque se puede probar demasiado deprisa por fuerza bruta.

BCrypt o Argon2. Se descartan porque exigen una dependencia nueva y PBKDF2 viene con Java.

### Justificación

Cumple el criterio del PUD (hash con sal, librerías estándar) sin tocar el código de otros casos de uso. Separar `credencial` de `usuario` deja a CU18 gestionar quién es el usuario y a CU23 cómo demuestra que lo es.

### Estado

⏳ Pendiente de aprobación

---

## DEC-162: Sesión y protocolo de acceso

**Fecha:** 14/12/2026

### Decisión

El cliente abre una conexión por petición (DEC-039), así que el servidor no puede asociar la sesión a la conexión. Por eso:

- `INICIAR_SESION;identificador;contrasena` responde `OK;token;idUsuario;rol`. El token son 128 bits aleatorios (`SecureRandom`) en Base64 URL. `CERRAR_SESION;token` responde `OK` y es idempotente.
- Las sesiones están en memoria del servidor (`ConcurrentHashMap` en `SesionService`). Si el servidor se reinicia, se pierden y los clientes vuelven al acceso (`SESION_NO_VALIDA`).
- Toda otra petición se envía dentro de un sobre: `SESION;token;OPERACION;a;b`. `ManejadorPeticiones` lo valida con `VerificacionSesion` y entrega a la operación los campos de siempre. **Ninguna operación de otro caso de uso cambia su formato ni sus pruebas.**
- En el cliente, `SesionCliente.envolver(peticion)` añade el sobre si hay sesión y devuelve la petición igual si no la hay. Cada `Servicio*Socket` lo llama en su método `enviar` (una línea en 16 clases).
- `ManejadorPeticiones.exigirSesion(verificacion, publicas)` es opcional: sin llamarla se comporta como ahora. Se llama en el arranque real del servidor.
- Tras entrar, `AplicacionCliente` rellena `radiodiagnostico.medico`, `.paciente` o `.usuario` con el `idUsuario` de la sesión, según el rol. Las fábricas de los servicios no cambian: es el cambio de fuente que anunciaban DEC-072, DEC-099 y DEC-111.
- Con `-Dradiodiagnostico.modo=memoria` se puede seguir arrancando con `-Dradiodiagnostico.rol=...` para probar sin servidor (DEC-136); con sockets el acceso es obligatorio.
- CU18 usará `VerificacionSesion` para conocer el rol en su control de permisos: CU23 identifica y CU18 autoriza.

### Alternativas consideradas

Añadir el token como primer campo de cada operación. Se descarta porque cambia el formato y las pruebas de los 20 casos de uso ya integrados.

Controlar el acceso solo en el cliente (pantalla de acceso antes del menú). Se descarta porque el servidor seguiría atendiendo a quien envíe las peticiones sin pasar por la pantalla, y no se cumpliría que no se llegue a ningún dato clínico sin autenticarse.

Un cliente de red común para los 16 servicios. Se descarta por ser una refactorización mayor que una línea por clase.

### Justificación

Es la forma de que el servidor exija la sesión sin cambiar las operaciones existentes (abierto/cerrado) y con el menor número de líneas tocadas en código ajeno.

### Estado

⏳ Pendiente de aprobación

---

## DEC-163: Estructura del servidor y del cliente de CU23

**Fecha:** 14/12/2026

### Decisión

Se sigue la estructura de CU12 y CU13 (DEC-059, DEC-091 y DEC-092):

| Módulo | Clases |
|---|---|
| `comun` | `DatosAcceso`, `Sesion`, `ValidadorAcceso`, `ProtocoloAcceso` y el bloque `// --- CU23 ---` de `CodigoError` (`CREDENCIALES_INCORRECTAS`, `CUENTA_BLOQUEADA`, `CUENTA_DESACTIVADA`, `SESION_NO_VALIDA`) |
| `servidor` · `autenticacion` | `IAutenticacionService` y `AutenticacionService` (iniciar sesión), `ISesionService`, `VerificacionSesion` y `SesionService` (crear, cerrar y verificar), `HasheadorContrasenas`, `AutenticacionException`, `ICredencialDAO`, `CredencialDAO` y `CuentaAcceso` |
| `servidor` · `red` | `OperacionesAcceso` (registra las dos operaciones); `ManejadorPeticiones` gana `exigirSesion` |
| `cliente` · `presentacion` | `PantallaAcceso` (+ FXML), sin lógica; `AplicacionCliente` arranca en ella |
| `cliente` · `logica` | `GestorAccesoCliente` y `MensajesAcceso`; reutiliza `Resultado` |
| `cliente` · `servicio` | `ServicioAcceso`, `ServicioAccesoSocket`, `ServicioAccesoEnMemoria`, `FabricaServicioAcceso`, `ExcepcionServicioAcceso` y `SesionCliente` |

- `AutenticacionService` recibe en el constructor `ICredencialDAO`, `ISesionService`, `HasheadorContrasenas` y `Clock` (patrón de `CitaService`). `ManejadorPeticiones` recibe `VerificacionSesion`, una interfaz funcional como `ComprobacionPaciente` (DEC-064). Las pruebas usan DAO y servicios falsos hechos a mano.
- Hasta que CU18 esté integrado, el DAO se prueba contra una tabla `usuario` mínima en H2; el nombre y tipo de las columnas de `usuario` se acuerdan con CU18 antes de implementar.
- Con SOLID: responsabilidad única (hasheador, sesión, DAO, negocio y red separados), abierto/cerrado (el sobre de sesión no cambia las operaciones), Liskov (servicio por sockets y en memoria intercambiables), segregación (`VerificacionSesion` de un método para quien solo valida) e inversión de dependencias (los servicios dependen de interfaces).
- La cobertura de ramas ≥ 75 % se mide sin `presentacion` (DEC-060).

### Alternativas consideradas

Una sola interfaz `IAutenticacionService` con iniciar, cerrar y validar. Se descarta porque obligaría a `ManejadorPeticiones` y a CU18 a depender de operaciones que no usan.

Crear una entidad `Usuario` propia en `comun`. Se descarta porque ya la define CU18.

### Justificación

Repite la estructura de los casos de uso aprobados, reutiliza todo lo que CU12 y CU13 ya ofrecen y limita lo nuevo a lo que RF23 necesita.

### Estado

⏳ Pendiente de aprobación

---

## DEC-164: Alcance de CU24 «Crear copia de seguridad»

**Fecha:** 14/12/2026

### Decisión

RF24 pide que el administrador pueda crear una copia de seguridad de la base de datos en cualquier momento. CU24 cubre dos operaciones:

- **Crear una copia.** El servidor vuelca la base de datos completa (estructura y datos de todas las tablas) a un fichero SQL de su carpeta de copias, sin pararse.
- **Ver las copias.** Lista de los ficheros de la carpeta de copias, de la más reciente a la más antigua, con nombre, fecha y hora y tamaño.

La copia se queda en la máquina del servidor: el cliente no la descarga. Las copias no se borran ni se modifican desde la aplicación.

Quedan fuera y se anotan como cuestiones abiertas: restaurar desde la aplicación, borrar o rotar copias antiguas, programar copias automáticas, copiar los ficheros de las imágenes de CU09 (DEC-071), registrar la copia en la auditoría de CU19 y añadir sus permisos al catálogo de CU18.

La restauración se hace a mano con el procedimiento de `docs/diseno/CU24/CU24_Diseno.md`, que es el que sigue la prueba de restauración del Plan de calidad (restauración completa en menos de 30 minutos, con acta en la wiki).

### Alternativas consideradas

- Restaurar desde la aplicación. Se descarta: RF24 no lo pide, y sustituir la base de datos que está usando el propio servidor obliga a parar el resto de operaciones y a resolver qué pasa con las sesiones abiertas (DEC-162).
- Descargar la copia en el cliente. Se descarta: la copia contiene datos clínicos de todos los pacientes y sacarla de la máquina del servidor aumenta el riesgo sin que RF24 lo pida. Además, habría que transferir ficheros grandes por un protocolo de líneas de texto (DEC-039).
- Copiar también la carpeta de las imágenes. Se descarta por ahora: RF24 habla de la base de datos, y empaquetar ficheros binarios es otro problema con otra estimación.

### Justificación

Es lo que pide RF24, más la lista, sin la que el administrador no puede comprobar qué copias existen. Encaja en las 20 h de It24 y no cambia el código de ningún otro caso de uso (DEC-052).

### Estado

⏳ Pendiente de aprobación

---

## DEC-165: Volcado de la base de datos con mysqldump

**Fecha:** 14/12/2026

### Decisión

El volcado lo hace la herramienta del propio gestor, `mysqldump`, que el servidor ejecuta como proceso externo:

```
mysqldump --defaults-extra-file=<fichero temporal de credenciales> --single-transaction --no-tablespaces
          --hex-blob --default-character-set=utf8mb4 --result-file=<fichero temporal> radiodiagnostico
```

- `--single-transaction`: todas las tablas son InnoDB, así que el volcado lee una instantánea consistente dentro de una transacción, sin bloquear las tablas ni parar el servidor (RN-02).
- `--no-tablespaces`: desde MySQL 8.0.21, volcar los *tablespaces* exige el privilegio global `PROCESS`, y el usuario `radiodiagnostico` solo tiene privilegios sobre su base de datos (`00_usuario.sql`).
- Sin `--databases`: el fichero no lleva `CREATE DATABASE` ni `USE`, así que se puede restaurar en cualquier base de datos vacía.
- Credenciales: el servidor escribe el usuario, la contraseña, el *host* y el puerto en un fichero temporal `[client]` con permisos de solo el propietario, se lo pasa con `--defaults-extra-file` y lo borra al terminar. La contraseña nunca va en la línea de órdenes (visible con `ps`), ni en los mensajes, ni en el registro (RN-08).
- *Host*, puerto y nombre de la base de datos se obtienen de `radiodiagnostico.bd.url` (`DatosConexionMysql`). La orden o la ruta de `mysqldump` se configura con `radiodiagnostico.copias.mysqldump` (por defecto, `mysqldump`).
- El volcado es correcto solo si el proceso termina con código 0, el fichero no está vacío y su última línea empieza por `-- Dump completed` (la escribe `mysqldump` al terminar). Si no, es `VOLCADO_FALLIDO`.
- Si no se puede lanzar el proceso, es `HERRAMIENTA_NO_DISPONIBLE`. Si no termina en 10 minutos, se mata y es `TIEMPO_AGOTADO` (RN-10).
- El volcado está detrás de `IVolcadorBaseDatos`, y la ejecución del proceso detrás de `IEjecutorProcesos`. Así, el servicio y la orden se prueban sin MySQL (DEC-093).

Se ha comprobado con MySQL 8.4 y la base de datos de desarrollo: la orden termina con código 0 en 0,3 s y no pide `PROCESS`. Con una contraseña incorrecta termina con código 2 y deja **un fichero vacío** con el nombre pedido, por eso se escribe primero en un temporal (DEC-166).

### Alternativas consideradas

- Volcado propio en Java por JDBC (leer cada tabla y escribir los `INSERT`). Se descarta: hay que reproducir los tipos, las claves y el orden de las tablas, y es más difícil que la copia sea consistente. El PUD ya preveía apoyarse en la herramienta del gestor.
- Pasar la contraseña con `-p<contraseña>` o con la variable `MYSQL_PWD`. Se descarta: la primera se ve con `ps` y `mysqldump` avisa de que es inseguro; la segunda está desaconsejada en la documentación de MySQL.
- Bloquear las tablas (`--lock-all-tables`). Se descarta porque pararía las demás operaciones mientras dura la copia.

### Justificación

Es la herramienta oficial del gestor, la copia es consistente sin parar el servidor y el resultado se restaura con el cliente `mysql` de siempre. El coste es una dependencia externa en la máquina del servidor, que se configura y cuyo fallo se informa con su propio motivo.

### Estado

⏳ Pendiente de aprobación

---

## DEC-166: Almacén de las copias: carpeta, nombre y publicación

**Fecha:** 14/12/2026

### Decisión

- **Carpeta.** `radiodiagnostico.copias` (por defecto, `copias`, relativa al directorio de trabajo del servidor, como `imagenes` en DEC-071). Se crea al hacer la primera copia. Si no se puede crear o no se puede escribir en ella, el motivo es `DESTINO_NO_ESCRIBIBLE`.
- **Nombre.** `copia_radiodiagnostico_AAAAMMDD_HHMMSS.sql`, con la fecha y la hora del reloj del servidor (`Clock`, como el resto de servicios). Si ya existe, se prueba con `_2`, `_3`… antes de `.sql`. Una copia nunca sustituye a otra.
- **Publicación.** `mysqldump` escribe en `<nombre>.parcial`, en la misma carpeta. Solo si el volcado es correcto (DEC-165) se renombra a `<nombre>` con `Files.move` sin `REPLACE_EXISTING` (no con `ATOMIC_MOVE`, que en Linux sustituiría un fichero que ya existiera): si el destino existe, falla y se usa el siguiente nombre libre. Dentro de la misma carpeta es un renombrado, así que el fichero solo aparece con su nombre definitivo cuando está completo. Si el volcado falla, el `.parcial` se borra. Donde hay permisos POSIX, la copia publicada queda con `rw-------`, porque tiene datos clínicos.
- **Una a la vez.** `CopiaSeguridadService` tiene un `AtomicBoolean` (`compareAndSet`): una petición que llega con otra copia en curso no espera, se rechaza con `COPIA_EN_CURSO`. No es un cerrojo reentrante, así que también se rechaza si llega por el mismo hilo.
- **Lista.** Solo los ficheros cuyo nombre cumple `copia_radiodiagnostico_\d{8}_\d{6}(_\d+)?\.sql`, ordenados por fecha y hora del nombre y luego por sufijo, de más reciente a más antigua. Los `.parcial` que dejara un servidor caído a mitad de una copia y cualquier otro fichero se ignoran. Si la carpeta no existe, la lista está vacía.
- **Al cliente solo le llega el nombre**, nunca la ruta del servidor (RN-08).

### Alternativas consideradas

- Guardar las copias en una tabla de la base de datos con su ruta. Se descarta: la copia vive fuera de la base de datos y, al restaurar una copia antigua, la tabla diría que existen copias que no estaban cuando se hizo. Leer la carpeta siempre dice la verdad.
- Esperar a que termine la copia en curso en lugar de rechazar. Se descarta: el cliente se quedaría bloqueado sin saber por qué, y dos copias seguidas del mismo instante no aportan nada.

### Justificación

El nombre con fecha y hora ordena las copias y hace que una nunca pise a otra. La publicación atómica evita confundir una copia a medias con una buena, que es lo que pasaría con un fallo de `mysqldump`.

### Estado

⏳ Pendiente de aprobación

---

## DEC-167: Operaciones del protocolo de sockets para CU24

**Fecha:** 14/12/2026

### Decisión

Formato de DEC-057. Las dos operaciones viajan dentro del sobre de la sesión `SESION;token;…` (DEC-162):

| Operación | Petición | Respuesta correcta |
|---|---|---|
| Crear una copia | `CREAR_COPIA_SEGURIDAD` | `OK;nombre;fechaHora;tamano` |
| Ver las copias | `LISTAR_COPIAS_SEGURIDAD` | `OK;n;nombre1;fechaHora1;tamano1;…` |

- `fechaHora` es `uuuu-MM-dd'T'HH:mm:ss` y `tamano`, el número de bytes. `n` es el número de copias (0 si no hay ninguna).
- Si llega algún argumento, la respuesta es `PETICION_NO_VALIDA`.
- Códigos de error nuevos, en el bloque `// --- CU24 ---` de `CodigoError`: `COPIA_EN_CURSO` y `COPIA_FALLIDA`. `COPIA_FALLIDA` lleva el motivo en el tercer campo (`Protocolo.respuestaErrorConDetalle`), que es uno de `MotivoFalloCopia`: `HERRAMIENTA_NO_DISPONIBLE`, `DESTINO_NO_ESCRIBIBLE`, `VOLCADO_FALLIDO` o `TIEMPO_AGOTADO`. El detalle técnico (la salida de error de `mysqldump`) solo va al registro del servidor.
- Tiempo de espera en el cliente: `CREAR_COPIA_SEGURIDAD` espera la respuesta hasta 11 minutos (un minuto más que el límite del volcado, RN-10). La conexión y `LISTAR_COPIAS_SEGURIDAD` siguen con los 5 segundos de los demás servicios.

### Alternativas consideradas

- Crear la copia en segundo plano y que el cliente pregunte por su estado. Se descarta: con los datos del proyecto la copia tarda menos de un segundo, y añadiría una operación, un estado en el servidor y un sondeo en el cliente.
- Un código de error por motivo. Se descarta porque los cuatro son la misma situación para el cliente (la copia no se ha hecho) y solo cambia el mensaje.

### Justificación

Mismo formato que el resto de casos de uso. El motivo en el detalle permite un mensaje concreto sin multiplicar los códigos de error.

### Estado

⏳ Pendiente de aprobación

---

## DEC-168: Estructura del servidor y del cliente de CU24

**Fecha:** 14/12/2026

### Decisión

Mismo patrón en capas que CU20 (DEC-158) y CU16:

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaCopiasSeguridad`, `TareaCopiasSeguridad` |
| Lógica del cliente | cliente · `logica` | `GestorCopiasSeguridadCliente`, `ResultadoCopiasSeguridad`, `MensajesCopiasSeguridad`, `FormatosCopiasSeguridad` |
| Servicio de red | cliente · `servicio` | `ServicioCopiasSeguridad`, `ServicioCopiasSeguridadSocket`, `ServicioCopiasSeguridadEnMemoria`, `FabricaServicioCopiasSeguridad`, `ExcepcionServicioCopiasSeguridad` |
| Contrato compartido | comun · `dominio` y `protocolo` | `CopiaSeguridad`, `MotivoFalloCopia`, `ProtocoloCopiasSeguridad` |
| Red del servidor | servidor · `red` | `OperacionesCopiasSeguridad` |
| Negocio | servidor · `copiasseguridad` | `ICopiaSeguridadService`, `CopiaSeguridadService`, `CopiaSeguridadException`, `AlmacenCopias` |
| Volcado | servidor · `copiasseguridad` | `IVolcadorBaseDatos`, `VolcadorMysqldump`, `DatosConexionMysql`, `IEjecutorProcesos`, `EjecutorProcesos`, `ResultadoProceso` |

- `Configuracion` añade `COPIAS` y `MYSQLDUMP` con sus valores por defecto. `Principal` crea el `VolcadorMysqldump` con la URL, el usuario y la contraseña de la base de datos y se lo pasa a una sobrecarga nueva de `Servidor.crear`. Las sobrecargas que ya existen usan un volcador «no configurado» que responde `HERRAMIENTA_NO_DISPONIBLE`, así que las pruebas de los demás casos de uso no cambian.
- `AplicacionCliente` añade la pestaña «Copias de seguridad (CU24)» a la ventana del administrador y la pantalla `copiasseguridad` (DEC-136). La pantalla usa una tarea en segundo plano, como el resto, para no congelarse mientras dura la copia.
- `ServicioCopiasSeguridadSocket` envuelve la petición con `SesionCliente.envolver` (DEC-162).
- No hay tablas nuevas. No se cambia el código de ningún otro caso de uso.

### Alternativas consideradas

Poner la ejecución de `mysqldump` directamente en el servicio. Se descarta porque no se podría probar sin MySQL ni la herramienta instalada, y H2 no tiene `mysqldump` (DEC-093).

### Justificación

Mantiene la estructura que ya conoce el equipo y aísla lo único que depende del sistema operativo (lanzar un proceso) detrás de dos interfaces pequeñas que se sustituyen en las pruebas.

### Estado

⏳ Pendiente de aprobación

---

## DEC-169: Captura automática y centralizada de la auditoría (CU19)

**Fecha:** 15/12/2026

### Decisión

CU19 audita las escrituras relevantes (altas, modificaciones y bajas lógicas) y los accesos a datos clínicos, incluidos los intentos fallidos o denegados; no audita las consultas que no muestran datos de paciente (RN-05).

- La captura es **centralizada en `ManejadorPeticiones`**: tras atender una operación auditada, el manejador llama
a `IAuditoriaService.registrar(DatosEventoAuditoria)` construyendo el DTO con `AuditoriaEventos`
(`escritura`, `accesoClinico` o `intentoDenegado`) y los datos del catálogo de operaciones (operación, descripción,
módulo/CU, entidad, identificador, paciente, resultado, motivo, detalle y `acceso_clinico`). Ningún caso de uso escribe
directamente en la tabla `auditoria`.
- El usuario y el rol se toman de la sesión CU23 (DEC-162); DEC-072 queda como histórico.
- Si el registro de auditoría falla, se registra el error y se informa, pero la operación continúa y su resultado no
se altera (RN-07).
- Cada evento guarda **quién** (usuario y rol de la sesión CU23), **qué** (operación y
descripción), **cuándo** (fecha y hora), **sobre qué** (módulo/CU, entidad, identificador y paciente) y el
**resultado** con su motivo (RN-04). Los accesos a datos clínicos se marcan con `acceso_clinico = TRUE`.
- El registro es **append-only**: `AuditoriaDAO` solo ejecuta `INSERT` y `SELECT`; no hay operación de edición ni de borrado (RN-03). La retención es indefinida y la aplicación no purga el registro (RN-10); la copia de seguridad de CU24 incluirá la tabla.
- No se guardan datos clínicos ni texto libre con información del paciente, solo identificadores (RN-06).
- La captura se hace **fuera de la transacción de negocio**: si falla, se informa pero no se revierte ni se altera el resultado de la operación auditada (RN-07).
- **Alcance aprobado (CU19_Diseno.md, apartado 3.1):** se auditan todas las escrituras implementadas que modifiquen datos, todas las lecturas clínicas que accedan a datos de paciente (CU03, CU05, CU06, CU07, CU08, CU09, CU10, CU15), las escrituras/lecturas de CU01, CU02, CU04, CU14, CU17, CU20, CU22 y CU24, y los intentos de login fallidos de CU23 (`rol = DESCONOCIDO`). Nunca se registran contraseñas ni tokens. `CU18` se añadirá a este alcance cuando exista y tenga operaciones registradas en `ManejadorPeticiones`.

### Alternativas consideradas

Capturar manualmente en cada caso de uso. Se descarta porque duplica código y es fácil olvidar alguna escritura.

Usar disparadores (`TRIGGER`) de la base de datos. Se descarta porque no conocen el usuario ni el rol de la sesión y complican la compatibilidad MySQL/H2.

Interceptar las peticiones en `ManejadorPeticiones` (nivel de petición/socket). Se elige porque conoce
la operación, el resultado de negocio y la sesión CU23; no es necesario tocar cada servicio.

### Justificación

Centraliza la captura en un único punto, desacopla la auditoría de la lógica de cada caso de uso y cumple la modularidad de ISO 25010. Separarla de la transacción garantiza que auditar nunca cambia el resultado de la operación.

### Estado

⏳ Pendiente de aprobación

---

## DEC-170: Modelo y tabla de auditoría (CU19)

**Fecha:** 15/12/2026

### Decisión

Se añaden al módulo `comun` los `record` `EventoAuditoria`, `DatosEventoAuditoria`, `FiltroAuditoria` y `PaginaEventos`, y los enumerados `ResultadoEvento` (`EXITO`, `FALLO`, `DENEGADO`) y `TipoAuditoria` (`ACTIVIDADES`, `ACCESOS_CLINICOS`).

Se crea la tabla `auditoria`:

| Columna | Tipo | Notas |
|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | Clave primaria; desempata el orden |
| `fecha_hora` | `DATETIME` | Momento del evento |
| `id_usuario` | `VARCHAR(20)` | Identificador provisional (DEC-072) |
| `rol` | `VARCHAR(30)` | Rol del usuario en el momento del evento |
| `operacion` | `VARCHAR(40)` | Código de la operación |
| `descripcion_operacion` | `VARCHAR(120)` | Descripción breve, sin datos clínicos |
| `modulo` | `VARCHAR(10)` | Módulo o CU de origen |
| `entidad` | `VARCHAR(30)` | Entidad afectada, si aplica |
| `id_entidad` | `VARCHAR(40)` | Identificador de la entidad, si aplica |
| `paciente` | `VARCHAR(20)` | Identificador del paciente, si aplica |
| `resultado` | `VARCHAR(10)` | `EXITO`, `FALLO` o `DENEGADO` |
| `motivo` | `VARCHAR(255)` | Motivo del fallo o de la denegación |
| `detalle` | `VARCHAR(255)` | Descripción breve, sin datos clínicos |
| `acceso_clinico` | `BOOLEAN` | `TRUE` si el evento es un acceso a datos clínicos |

- **No hay claves ajenas**: la auditoría debe sobrevivir a las bajas lógicas y no existe tabla `usuario` hasta CU23; paciente y usuario se guardan como identificadores.
- Hay índices por `fecha_hora`, `(id_usuario, fecha_hora)`, `(modulo, fecha_hora)`, `(paciente, fecha_hora)` y `(acceso_clinico, fecha_hora)` para los filtros y el orden.
- `acceso_clinico` evita deducir el tipo de acceso del texto libre y permite resolver el flujo 6.3 con la misma consulta.
- La tabla es compatible con MySQL y H2 en modo MySQL (DEC-093).

### Alternativas consideradas

Guardar el evento como un `TEXT` con JSON. Se descarta porque los filtros por usuario, módulo, paciente y resultado obligarían a leer y parsear toda la tabla.

Crear una tabla por módulo. Se descarta porque la consulta del administrador es transversal y necesitaría unir todas.

Poner claves ajenas a `paciente` y `usuario`. Se descarta porque la auditoría no debe impedir la baja lógica de un paciente y el usuario aún no existe.

### Justificación

Un modelo plano, con índices por los filtros reales, resuelve la consulta paginada en el servidor y conserva el histórico aunque cambien o se den de baja las entidades auditadas.

### Estado

⏳ Pendiente de aprobación

---

## DEC-171: Servicio de consulta de solo lectura y autorización (CU19)

**Fecha:** 15/12/2026

### Decisión

CU19 tiene su propio servicio (`IAuditoriaService` / `AuditoriaService`) y su propio DAO (`IAuditoriaDAO` / `AuditoriaDAO`) en el paquete `servidor.auditoria`, además de `AuditoriaEventos`, `AutorizacionAuditoria`, `ValidadorAuditoria` y `AuditoriaException`.

- `registrar(datos)` completa la fecha con el `Clock` y hace un `INSERT`; no modifica otras tablas.
- `consultar(filtros, pagina, tamano)` valida los filtros, autoriza al administrador, cuenta el total y devuelve una página de 50 eventos como máximo, ordenada por `fecha_hora DESC, id DESC`. La ventana por defecto es Desde = hoy − 30 días y Hasta = hoy, ambas inclusive.
- `tipo = ACCESOS_CLINICOS` añade `acceso_clinico = TRUE`; el flujo 6.3 no tiene servicio propio.
- Si se filtra por paciente, se comprueba con `IPacienteService.comprobar` (FA-03).
- `obtener(idEvento)` devuelve todos los campos del evento o `EVENTO_NO_ENCONTRADO`.
- Si el rol no es administrador, se registra un intento `DENEGADO` y se lanza `ACCESO_DENEGADO` (FA-05). Es el único caso en que una consulta escribe: el intento denegado.
- La consulta en sí es de solo lectura (CA-12) y no se guarda ni se exporta.

### Alternativas consideradas

Paginar en el cliente trayendo todos los eventos. Se descarta porque el registro crece sin límite y la consulta debe filtrar y paginar en el servidor (ISO 25010, eficiencia).

Filtrar en memoria en el servicio. Se descarta por el mismo motivo: el `WHERE` y el `COUNT(*)` van a la base de datos.

### Justificación

Repite la estructura de CU03, CU05 y CU21: un servicio de consulta de solo lectura con un DAO que únicamente lee, más un punto de captura separado. La autorización se concentra en `AutorizacionAuditoria`.

### Estado

⏳ Pendiente de aprobación

---

## DEC-172: Protocolo de sockets y errores de CU19

**Fecha:** 15/12/2026

### Decisión

Se añade `ProtocoloAuditoria` (módulo `comun`) con el formato y escape de DEC-057:

- `CONSULTAR_ACTIVIDADES;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano` → `OK;total;pagina;tamano;<evento>*n`.
- `CONSULTAR_ACCESOS_CLINICOS;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano` → igual que la anterior, restringida a accesos clínicos.
- `OBTENER_EVENTO;idEvento` → `OK;<evento>`.

`<evento>` tiene 14 campos: `id;fechaHora;usuario;rol;operacion;descripcionOperacion;modulo;entidad;idEntidad;paciente;resultado;motivo;detalle;accesoClinico`.

- `desde` y `hasta` son `aaaa-mm-dd`; `fechaHora` es `aaaa-mm-ddThh:mm:ss`.
- Los campos opcionales van vacíos; un texto con «;» se conserva por el escape.
- Errores: se reutilizan `CAMPO_OBLIGATORIO`, `CAMPO_NO_VALIDO` (con el campo), `PACIENTE_NO_ENCONTRADO`, `PETICION_NO_VALIDA` y `ERROR_INTERNO`. Se añaden al bloque `// --- CU19 ---` de `CodigoError` los códigos `ACCESO_DENEGADO` y `EVENTO_NO_ENCONTRADO`. `SIN_CONEXION` y `RESPUESTA_NO_VALIDA` los genera solo el cliente.

### Alternativas consideradas

Reutilizar `ProtocoloOperaciones` (CU22) o `ProtocoloEstadisticas` (CU21). Se descarta porque la consulta de auditoría tiene sus propios filtros y su propio formato de evento.

### Justificación

Mantiene la forma del resto de protocolos y aísla CU19, sin cambiar los contratos de otros casos de uso.

### Estado

⏳ Pendiente de aprobación

---

## DEC-173: Estructura del cliente y pantalla de auditoría (CU19)

**Fecha:** 15/12/2026

### Decisión

El cliente sigue la estructura en capas de los demás casos de uso (DEC-059):

| Capa | Clases |
|---|---|
| Presentación (`presentacion`) | `PantallaAuditoria` (+ FXML) y `TareaAuditoria`. Sin lógica |
| Lógica (`logica`) | `GestorAuditoriaCliente`, `ResultadoAuditoria`, `MensajesAuditoria` y `FormatosAuditoria` |
| Servicio de red (`servicio`) | `IServicioAuditoria`, `ServicioAuditoriaSocket`, `ServicioAuditoriaEnMemoria`, `FabricaServicioAuditoria` y `ExcepcionServicioAuditoria` |

- Es la pestaña «Auditoría (CU19)» de la ventana del administrador. También se abre con `-Dradiodiagnostico.pantalla=auditoria`.
- El usuario y el rol se toman de la sesión CU23 (`SesionCliente`); DEC-072 queda como histórico.
- Una sola pantalla con los filtros (Desde y Hasta por defecto los últimos 30 días, Usuario, Operación/módulo, Paciente y Resultado), una tabla paginada de 50 eventos por página y un panel de detalle. No ofrece acciones de modificación, borrado, exportación ni impresión.
- Si faltan datos o no hay conexión, se marca el campo o se avisa conservando los filtros escritos (FA-01, FA-06, CA-08, CA-14).
- La lógica se concentra en `GestorAuditoriaCliente`, que es lo único que se prueba con JUnit; la cobertura excluye el paquete `presentacion` (DEC-060). El cliente nunca accede a la base de datos: todo pasa por sockets (DEC-039).

### Alternativas consideradas

Una pantalla distinta para los accesos clínicos. Se descarta porque el flujo 6.3 solo cambia el filtro; una pestaña o un selector dentro de la misma pantalla evita duplicar la tabla y el detalle.

Permitir exportar el registro a CSV. Se descarta porque la especificación no lo pide y amplía el alcance.

### Justificación

Repite la estructura de CU03, CU05 y CU21 y mantiene la pantalla sin lógica, con el rol de la
sesión CU23 (DEC-072 queda como histórico).

### Estado

⏳ Pendiente de aprobación

---

## Historial de modificaciones

| Fecha | Cambio |
|---------|---------|
| 15/10/2026 | Creación inicial del documento de decisiones. |
| 20/10/2026 | Incorporadas las decisiones DEC-017 a DEC-022 derivadas de la segunda reunión de seguimiento. |
| 20/10/2026 | Actualizadas las decisiones DEC-009 y DEC-015 con información adicional sobre gestión documental y gestión de restricciones. |
| 10/11/2026 | Corregida la numeración de decisiones a partir de la duplicidad detectada en DEC-017. |
| 10/11/2026 | Incorporadas las decisiones DEC-024 a DEC-029 derivadas de la cuarta reunión de seguimiento. |
| 17/11/2026 | Incorporadas las decisiones DEC-030 a DEC-038 derivadas de la planificación de la fase de implementación y revisión documental. |
| 17/11/2026 | Concretadas DEC-032, DEC-033 y DEC-034. Incorporada la decisión DEC-039 sobre comunicación por sockets. |
| 23/11/2026 | Incorporadas las decisiones DEC-042 a DEC-048 derivadas de la especificación de CU13 (pendientes de aprobación). |
| 24/11/2026 | Incorporadas las decisiones DEC-049 a DEC-054 derivadas de la sexta reunión de seguimiento (reparto individual de casos de uso, actualización del PUD, alcance de análisis, pruebas cruzadas y trabajo teórico). |
| 25/11/2026 | Incorporadas las decisiones DEC-055 a DEC-060 derivadas del diseño de CU12 (datos del paciente, búsqueda por DNI, protocolo, módulo comun, estructura del cliente y cobertura), pendientes de aprobación. |
| 25/11/2026 | Incorporada la decisión DEC-061 (operación COMPROBAR_PACIENTE para CU13), pendiente de aprobación. |
| 25/11/2026 | Incorporadas las decisiones DEC-062 a DEC-067 derivadas del diseño de CU13 (modelo de la cita, interfaz del servicio, comprobación del paciente, protocolo, tablas y enlace con la solicitud), pendientes de aprobación. |
| 26/11/2026 | Incorporadas las decisiones DEC-074 a DEC-080 derivadas del diseño de CU10 (modelo de la prueba, interfaces, registro atómico, estados, protocolo, tablas y cliente), pendientes de aprobación. |
| 26/11/2026 | Incorporadas las decisiones DEC-091 a DEC-093 derivadas del diseño del servidor de CU12 (estructura e IPacienteService, acceso a MySQL y pruebas con H2), pendientes de aprobación. |
| 27/11/2026 | Incorporadas las decisiones DEC-081 a DEC-087 derivadas del diseño de CU06 (modelo de la solicitud, catálogo con requisitos, interfaz del servicio, protocolo, tablas, cliente y ciclo de vida), pendientes de aprobación. |
| 27/11/2026 | Incorporadas las decisiones DEC-088 a DEC-090 (enlace de la cita con la solicitud, liberación al cancelar la cita y adaptador de CU10), pendientes de aprobación. |
| 30/11/2026 | Incorporada la decisión DEC-094 (diagramas de análisis BCE y secuencia en PlantUML por caso de uso). |
| 01/12/2026 | Aprobada la decisión DEC-094 (sustituyendo a DEC-051) e incorporadas las decisiones DEC-095 a DEC-097 derivadas de la séptima reunión de seguimiento (orden secuencial de bloques/PR, reparto cruzado de pruebas y versionado de la primera *release*). |
| 07/12/2026 | Incorporadas las decisiones DEC-099 a DEC-102 derivadas del análisis y diseño de CU03 (identificación provisional del paciente, consulta de solo lectura, protocolo y datos visibles), pendientes de aprobación. |
| 07/12/2026 | Incorporada la decisión DEC-098 con la guía de versionado (X por release, Y por caso de uso cerrado, Z por hotfix; una sola versión para todo el proyecto), pendiente de aprobación. |
| 07/12/2026 | Incorporadas las decisiones DEC-103 a DEC-107 derivadas del diseño de CU02 (modelo de la notificación, interfaces, generación de avisos y reintentos, protocolo y tabla, y cliente), pendientes de aprobación. |
| 07/12/2026 | Incorporadas las decisiones DEC-108 y DEC-109 derivadas de la especificación de CU08 (agendas aplazadas a CU14 y cancelación de la solicitud y de su cita). Aprobadas todas las decisiones que estaban pendientes de aprobación o propuestas; en la DEC-083, `marcarCancelada` la usa también CU08. |
| 08/12/2026 | Modificada la decisión DEC-098 y la guía de versionado (versión 2.0) por indicación de la profesora: la 1.0.0 queda para la entrega final; el pom padre sube +0.1.0 en cada *release* y cada módulo +0.1.0 en cada iteración que lo modifica. Corregidas las versiones de `main` (0.1.0 / 0.5.0) y `develop` (0.1.0 / 0.7.0) y sustituido el tag `v1.0.0` por `v0.1.0`. |
| 08/12/2026 | Incorporadas las decisiones DEC-110 a DEC-116 derivadas del diseño de CU22 (ciclo de vida y caducidad, usuario provisional, tipos de operación y ejecutores, validación al guardar y al confirmar, protocolo y errores, modelo y tabla, y estructura del servidor y del cliente), pendientes de aprobación. |
| 08/12/2026 | Incorporada la decisión DEC-117 (agenda de CU14 por recurso, integración blanda con CU13 y códigos de error propios de agendas), aprobada. |
| 08/12/2026 | Incorporadas las decisiones DEC-118 a DEC-123 derivadas del análisis y diseño de CU14 (modelo de agenda y franjas, interfaz y reglas, protocolo y errores, tablas, integración con CU13 y estructura del cliente), pendientes de aprobación. |
| 09/12/2026 | Incorporada la decisión DEC-124 derivada del diseño de CU08 (detalle de la solicitud, operaciones `OBTENER_DETALLE_SOLICITUD` y `CANCELAR_SOLICITUD`, y consulta de agendas cubierta por CU14), pendiente de aprobación. |
| 12/12/2026 | Modificada la decisión DEC-098 y la guía de versionado (versión 2.1): tras cada *release*, el pom padre de `develop` pasa a la siguiente versión con `-SNAPSHOT`, pendiente de aprobación. |
| 12/12/2026 | Incorporadas las decisiones DEC-125 a DEC-128 derivadas del diseño de CU16 (cálculo de los informes operativos, servicio y consulta de solo lectura, protocolo y estructura del cliente), pendientes de aprobación. |
| 12/12/2026 | Incorporadas las decisiones DEC-129 a DEC-132 derivadas del análisis y diseño de CU11 (cálculo de las estadísticas del médico, servicio y consulta de solo lectura, protocolo y estructura del cliente), pendientes de aprobación. |
| 13/12/2026 | Incorporadas las decisiones DEC-133 a DEC-136 derivadas del diseño de CU21 (alcance y cálculo de las estadísticas globales, servicio y consulta de solo lectura, protocolo y estructura del cliente con el rol de administrador), pendientes de aprobación. |
| 13/12/2026 | Incorporadas las decisiones DEC-137 a DEC-142 derivadas del análisis y diseño de CU04 (alcance, modelo y validación, servicio y reglas, protocolo, tablas y estructura del cliente), pendientes de aprobación. |
| 13/12/2026 | Incorporadas las decisiones DEC-143 a DEC-146 derivadas del análisis y diseño de CU05 (servicio de consulta de solo lectura, protocolo, semántica de la próxima revisión y estructura del cliente), pendientes de aprobación. |
| 14/12/2026 | Aprobadas todas las decisiones que estaban pendientes de aprobación (DEC-110 a DEC-116 y DEC-118 a DEC-146), antes de la *release* 0.3.0. |
| 14/12/2026 | Incorporadas las decisiones DEC-147 a DEC-152 derivadas del análisis y diseño de CU17 (alcance, modelo y validación, servicio y reglas, protocolo, tabla del horario y estructura del cliente), pendientes de aprobación. |
| 14/12/2026 | Incorporadas las decisiones DEC-153 a DEC-158 derivadas del análisis y diseño de CU20 (alcance y modelo de los sistemas externos, servicio y reglas, adaptadores y sistema externo simulado, protocolo, tabla y estructura del cliente), pendientes de aprobación. |
| 14/12/2026 | Incorporada la decisión DEC-159 (unificación de las dos últimas *releases*, `v0.4.0` y `v1.0.0`, en la entrega final `v1.0.0` por falta de tiempo y eficiencia) y actualizados el Plan de Gestión de la Configuración y la guía de versionado (versión 2.2). |
| 14/12/2026 | Incorporadas las decisiones DEC-160 a DEC-163 derivadas del análisis y diseño de CU23 (alcance y reglas de acceso, almacenamiento de las credenciales, sesión y protocolo, y estructura del servidor y del cliente), pendientes de aprobación. |
| 14/12/2026 | Incorporadas las decisiones DEC-164 a DEC-168 derivadas del análisis y diseño de CU24 (alcance, volcado con mysqldump, almacén de las copias, protocolo y estructura del servidor y del cliente), pendientes de aprobación. |
| 15/12/2026 | Actualizada DEC-166 durante la implementación del servidor de CU24: la copia se publica con `Files.move` sin `ATOMIC_MOVE` (que en Linux sustituiría un fichero existente), queda con permisos `rw-------`, y la copia en curso se controla con un `AtomicBoolean` en lugar de un `ReentrantLock`. |
| 15/12/2026 | Incorporadas las decisiones DEC-169 a DEC-173 derivadas del diseño de CU19 (captura automática y centralizada, modelo y tabla de auditoría, servicio de solo lectura y autorización, protocolo de sockets y estructura del cliente), pendientes de aprobación. |
