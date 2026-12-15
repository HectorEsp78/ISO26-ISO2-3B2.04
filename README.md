# Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica (SESCAM)

**Ingeniería del Software II · Curso 2026/27 · Grupo `ISO26-ISO2-3B2.04`**

Aplicación cliente/servidor en Java 21 con arquitectura multimódulo Maven (`comun`, `servidor`, `cliente`), comunicación por sockets TCP, persistencia en MySQL e interfaz gráfica JavaFX.

- **Documentación y actas:** [Wiki del repositorio](https://github.com/HectorEsp78/ISO26-ISO2-3B2.04/wiki)
- **Registro de decisiones:** [DECISIONS.md](DECISIONS.md)
- **Planificación y diagramas:** carpeta `docs/`

---

## Casos de uso incluidos en la versión `0.3.0`

| Iteración | Caso de uso | Descripción |
|---|---|---|
| It1 | **CU12** · Gestionar pacientes | Alta, consulta por DNI, modificación y baja lógica de pacientes |
| It2 | **CU13** · Gestionar citas médicas | Asignación (con enlace a solicitud), búsqueda, reprogramación y cancelación de citas |
| It3 | **CU06** · Solicitar prueba diagnóstica | Creación y consulta de solicitudes diagnósticas y catálogo de tipos de prueba |
| It4 | **CU10** · Registrar realización de prueba | Registro de pruebas realizadas/canceladas e incidencias, actualizando cita y solicitud |
| It5 | **CU09** · Gestionar informes | Creación, edición, finalización y consulta de informes e imágenes diagnósticas |
| It6 | **CU01** · Gestionar citas | Consulta, confirmación, solicitud de cambio y cancelación de las citas propias por el paciente |
| It7 | **CU02** · Enviar notificación | Avisos de informe disponible, recordatorios de cita e instrucciones de preparación |
| It8 | **CU03** · Consultar historial de pruebas | Consulta por el paciente de sus pruebas y del detalle de cada una |
| It9 | **CU08** · Gestionar solicitudes de pruebas | Consulta, filtrado, detalle y cancelación de las solicitudes propias por el médico |
| It10 | **CU14** · Administrar agendas | Gestión de agendas y franjas horarias, y consulta de disponibilidad |
| It11 | **CU15** · Administrar listas de espera | Consulta de la lista, cambio de prioridad y asignación de huecos |
| It12 | **CU22** · Guardar estado de operaciones en curso | Guardado, recuperación, confirmación y descarte de operaciones sin terminar |
| It13 | **CU04** · Registrar incidencias y encuestas | Registro por el paciente de incidencias y encuestas de satisfacción |
| It14 | **CU05** · Consultar pruebas de seguimiento | Consulta por el paciente de sus seguimientos, su próxima revisión y su estado |
| It15 | **CU07** · Prescribir prueba de seguimiento | Prescripción por el médico de pruebas periódicas, con solicitudes generadas automáticamente |
| It16 | **CU11** · Consultar estadísticas | Estadísticas de actividad del médico |
| It17 | **CU16** · Generar informes operativos | Ocupación de las agendas, tiempos de espera y cancelaciones |
| It18 | **CU21** · Generar estadísticas globales | Estadísticas globales del sistema para el administrador |
---

## Estructura del proyecto

- **`comun/`**: entidades de dominio, validaciones y protocolo de mensajes TCP compartido entre cliente y servidor.
- **`servidor/`**: lógica de negocio, acceso a datos JDBC (MySQL en ejecución y H2 en memoria para pruebas), almacenamiento de imágenes y servidor de sockets.
- **`cliente/`**: interfaz gráfica JavaFX, controladores de presentación y clientes de servicio (`socket` y `memoria`).
- **`docs/`**: planificación (PUD), especificación de requisitos, casos de uso, diagramas PlantUML/PNG y planes de gestión.
- **`prompts/`**: registro de prompts utilizados en desarrollo asistido por IA.

---

## Requisitos previos

- **JDK 21** (Temurin / OpenJDK 21)
- **Apache Maven 3.9+**
- **MySQL 8+** (solo necesario para ejecutar el servidor en modo real; los tests usan H2 en memoria)

---

## Compilación, pruebas y cobertura

Desde la raíz del repositorio:

```bash
mvn -B verify
```

Este comando compila los tres módulos, ejecuta todas las pruebas unitarias e integración con JUnit 6 y verifica la cobertura de ramas mínima obligatoria del **75 %** con JaCoCo (`DEC-060`).

---

## Inicialización de la base de datos (MySQL)

1. Crear la base de datos y el usuario de desarrollo (una sola vez, como administrador de MySQL):

```bash
mysql -u root -p < servidor/src/main/resources/sql/00_usuario.sql
```

2. Crear las tablas del esquema y cargar los datos de ejemplo:

```bash
mysql -u radiodiagnostico -p radiodiagnostico < servidor/src/main/resources/sql/01_esquema.sql
mysql -u radiodiagnostico -p radiodiagnostico < servidor/src/main/resources/sql/02_datos.sql
```

---

## Arranque del servidor

Primero instala los módulos locales (si no lo has hecho ya) y arranca el servidor desde la carpeta `servidor`:

```bash
mvn -B install
cd servidor
mvn exec:java
```

Configuración por defecto (`servidor/src/main/resources/servidor.properties`), sobreescribible mediante `-Dclave=valor` o variables de entorno (`RADIODIAGNOSTICO_...`):

- `radiodiagnostico.puerto=5050`
- `radiodiagnostico.bd.url=jdbc:mysql://localhost:3306/radiodiagnostico`
- `radiodiagnostico.bd.usuario=radiodiagnostico`
- `radiodiagnostico.bd.contrasena=radiodiagnostico`
- `radiodiagnostico.imagenes=imagenes`
- `radiodiagnostico.copias=copias`: carpeta de las copias de seguridad de CU24 (DEC-166).
- `radiodiagnostico.copias.mysqldump=mysqldump`: orden o ruta de `mysqldump`, que tiene que estar instalado en la máquina del servidor para crear copias de seguridad (DEC-165).

---

## Arranque del cliente (JavaFX)

Desde la carpeta `cliente`:

```bash
cd cliente
mvn javafx:run
```

### Selección de rol, pantalla y modo de ejecución

Por defecto (`menu`) se abre la ventana con las pestañas correspondientes al rol indicado mediante `-Dradiodiagnostico.rol`:

- `administrativo` (por defecto): **Pacientes (CU12)**, **Citas médicas (CU13)**, **Agendas (CU14)**, **Listas de espera (CU15)**, **Operaciones guardadas (CU22)** e **Informes operativos (CU16)**.
- `medico`: **Solicitudes (CU06)**, **Seguimientos (CU07)**, **Mis solicitudes (CU08)**, **Pruebas (CU10)**, **Informes (CU09)**, **Disponibilidad (CU14)** y **Mis estadísticas (CU11)**.
- `paciente`: **Mis Citas (CU01)**, **Mi historial de pruebas (CU03)**, **Mis notificaciones (CU02)**, **Incidencias y encuestas (CU04)** y **Mis seguimientos (CU05)**.
- `administrador` (provisional hasta CU18): **Estadísticas globales (CU21)**, **Configuración (CU17)**, **Sistemas externos (CU20)**, **Copias de seguridad (CU24)** y **Auditoría (CU19)**.

También se puede abrir una pantalla concreta con `-Dradiodiagnostico.pantalla` (`pacientes`, `citas`, `agendas`, `disponibilidad`, `listasespera`, `miscitas`, `historial`, `notificaciones`, `incidencias`, `mis-seguimientos`, `solicitudes`, `seguimientos`, `missolicitudes`, `pruebas`, `informes`, `informesoperativos`, `estadisticas`, `estadisticasglobales`, `configuracion`, `integraciones`, `copiasseguridad` o `auditoria`). Las cinco últimas se abren en la ventana del administrador; `copiasseguridad` es la de CU24, que crea copias de seguridad de la base de datos con `mysqldump` en el servidor, y `auditoria` es la de CU19, una consulta de solo lectura del registro de auditoría.

Para ejecutar el cliente **sin servidor** usando datos de ejemplo en memoria (`-Dradiodiagnostico.modo=memoria`):

```bash
# Perfil Personal Administrativo (CU12 y CU13)
mvn javafx:run "-Dradiodiagnostico.modo=memoria" "-Dradiodiagnostico.rol=administrativo"

# Perfil Médico (CU06, CU10 y CU09)
mvn javafx:run "-Dradiodiagnostico.modo=memoria" "-Dradiodiagnostico.rol=medico"

# Perfil Administrador del sistema (CU21 y CU19)
mvn javafx:run "-Dradiodiagnostico.modo=memoria" "-Dradiodiagnostico.rol=administrador"
```

Para conectarse a un servidor en otro host o puerto:

```bash
mvn javafx:run "-Dradiodiagnostico.rol=medico" "-Dradiodiagnostico.host=localhost" "-Dradiodiagnostico.puerto=5050"
```

---

## Equipo

- **Héctor Espinosa Navarro** (coordinador)
- **Óscar Carrasco Ramírez** (secretario)
- **Alberto Calvo de Mora Riballo**
- **Álvaro Braojos Martín**
- **Carla Dacuña Fernández**
- **Pablo Pardo Sánchez**
