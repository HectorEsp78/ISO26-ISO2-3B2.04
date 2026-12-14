# CU23 Autenticarse · Diseño

**RF23 · Iteración 23 · Issues #252, #254 y #255 · Responsable: Carla Dacuña Fernández**
Versión 0.1 · 14/12/2026 · Borrador pendiente de la ficha de requisitos y de la aprobación del equipo

Este documento enlaza el diseño de CU23 con los diagramas (`docs/diagramas/CU23/`) y las decisiones DEC-160 a DEC-163, pendientes de aprobación. Parte de RF23, de la ficha de CU23 del PUD y de los criterios de aceptación provisionales de la issue padre; la ficha ampliada (`docs/casos-de-uso/CU23/`) todavía no existe y los valores entre corchetes son supuestos hasta que exista.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases (nuevas en negrita) |
|---|---|---|
| Presentación | cliente · `presentacion` | **`PantallaAcceso`** (+ FXML); `AplicacionCliente` (cambia: arranca en el acceso) |
| Lógica del cliente | cliente · `logica` | **`GestorAccesoCliente`**, **`MensajesAcceso`**; `Resultado` (CU12) |
| Servicio de red | cliente · `servicio` | **`ServicioAcceso`**, **`ServicioAccesoSocket`**, **`ServicioAccesoEnMemoria`**, **`FabricaServicioAcceso`**, **`ExcepcionServicioAcceso`**, **`SesionCliente`** |
| Contrato compartido | comun · `dominio` y `protocolo` | **`DatosAcceso`**, **`Sesion`**, **`ValidadorAcceso`**, **`ProtocoloAcceso`**; bloque `// --- CU23 ---` en `CodigoError`; `ErrorCampo` (CU12), `Protocolo`, `Respuesta` |
| Red del servidor | servidor · `red` | **`OperacionesAcceso`**; `ManejadorPeticiones` (cambia: una función nueva) |
| Negocio | servidor · `autenticacion` | **`IAutenticacionService`**, **`AutenticacionService`**, **`ISesionService`**, **`VerificacionSesion`**, **`SesionService`**, **`HasheadorContrasenas`**, **`AutenticacionException`** |
| Acceso a datos | servidor · `autenticacion` | **`ICredencialDAO`**, **`CredencialDAO`**, **`CuentaAcceso`** |

## 2. Interfaces y datos de `comun`

```java
// comun · dominio (lo que escribe el usuario; la contraseña no sale en toString)
public record DatosAcceso(String identificador, String contrasena) { }

// comun · dominio (lo que el servidor devuelve al entrar; el token es opaco para el cliente)
public record Sesion(String token, String idUsuario, Rol rol) { }   // Rol: el de CU18

// comun · dominio
public final class ValidadorAcceso {
    public List<ErrorCampo> validar(DatosAcceso datos);   // identificador 1-20, contraseña 1-128 [supuesto]
}

// servidor · autenticacion
public interface IAutenticacionService {
    /** @throws AutenticacionException CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO, CREDENCIALES_INCORRECTAS,
     *                                 CUENTA_BLOQUEADA o CUENTA_DESACTIVADA */
    Sesion iniciarSesion(DatosAcceso datos);
}
public interface ISesionService {
    Sesion crear(String idUsuario, Rol rol);
    void cerrar(String token);                  // idempotente
}
@FunctionalInterface
public interface VerificacionSesion {           // la usa ManejadorPeticiones (patrón de ComprobacionPaciente, CU13)
    Sesion verificar(String token);             // @throws AutenticacionException SESION_NO_VALIDA
}
public interface ICredencialDAO {
    Optional<CuentaAcceso> buscar(String identificador);
    void registrarFallo(String idUsuario, int intentosFallidos, Instant bloqueadoHasta);
    void reiniciarIntentos(String idUsuario);
}
// servidor · autenticacion (nunca viaja al cliente: lleva el hash)
public record CuentaAcceso(String idUsuario, Rol rol, boolean activo, String hash, String sal,
                           int intentosFallidos, Instant bloqueadoHasta) { }

// cliente · servicio
public interface ServicioAcceso {
    Sesion iniciarSesion(DatosAcceso datos);    // lanza ExcepcionServicioAcceso
    void cerrarSesion(String token);
}
```

**Protocolo** (`ProtocoloAcceso`, formato y escape de DEC-057):

| Operación | Petición | Respuesta correcta |
|---|---|---|
| `INICIAR_SESION` | `INICIAR_SESION;identificador;contrasena` | `OK;token;idUsuario;rol` |
| `CERRAR_SESION` | `CERRAR_SESION;token` | `OK` |
| Resto de operaciones | `SESION;token;OPERACION;a;b…` | La de la operación, sin cambios |

Errores nuevos: `CREDENCIALES_INCORRECTAS`, `CUENTA_BLOQUEADA` (con los minutos que faltan como detalle), `CUENTA_DESACTIVADA` y `SESION_NO_VALIDA`. Las operaciones públicas, que no necesitan sesión, son `PING`, `INICIAR_SESION` y `CERRAR_SESION`.

**Tabla** (`01_esquema.sql`, compatible con MySQL y H2, DEC-093):

```sql
CREATE TABLE IF NOT EXISTS credencial (
    id_usuario        <mismo tipo que usuario.id> PRIMARY KEY,
    hash              VARCHAR(64) NOT NULL,
    sal               VARCHAR(32) NOT NULL,
    intentos_fallidos INT NOT NULL DEFAULT 0,
    bloqueado_hasta   TIMESTAMP NULL,
    CONSTRAINT fk_credencial_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id),
    CONSTRAINT ck_credencial_intentos CHECK (intentos_fallidos >= 0)
);
```

## 3. Qué se reutiliza y qué es nuevo

**Se reutiliza sin modificar:**

| Elemento | De | Para qué |
|---|---|---|
| `Protocolo` (`componer`, `descomponer`, `escapar`, `respuestaError…`) y `Respuesta` | CU12 | Formato de mensajes y lectura de respuestas |
| `ErrorCampo` y el patrón de validador sin dependencias (`ValidadorPaciente`) | CU12 | Validar en cliente y servidor con las mismas reglas |
| `PacienteException` (patrón) | CU12 | `AutenticacionException` lleva `CodigoError` y campo |
| `FabricaConexiones`, `ErrorPersistencia` y el patrón del DAO con JDBC y `PreparedStatement` | CU12 | `CredencialDAO` |
| `OperacionesPacientes.registrar` (patrón) | CU12 | `OperacionesAcceso.registrar` |
| `@FunctionalInterface ComprobacionPaciente` (patrón) y `Clock` en el constructor del servicio | CU13 | `VerificacionSesion`; el reloj para el bloqueo |
| `Resultado`, `ExcepcionServicio` (patrón), `FabricaServicio` (patrón de `modo`, `host` y `puerto`) y el servicio en memoria | CU12 | Gestor, errores, fábrica y modo sin servidor |
| Tabla `usuario`, roles y `Rol` | CU18 | Quién es el usuario y qué rol tiene: CU23 no los crea |
| Identificadores provisionales (`idMedico`, DNI del paciente, `idUsuario`) | CU06, CU12, CU22 | Son el `identificador` de acceso |
| `ROL_*` y `abrirMenuPorRol` | `AplicacionCliente` | El menú de cada rol |

**Es nuevo** (todo lo de la columna «Clases» en negrita del apartado 1): dos DTO, un validador, el protocolo, cuatro códigos de error, la tabla `credencial`, el servicio de autenticación, el de sesión, el hasheador, el DAO y el acceso del cliente. No hay entidad nueva de usuario ni de rol.

**Cambia en código existente (mínimo imprescindible; hay que avisar a sus responsables):**

| Cambio | Dónde | Tamaño |
|---|---|---|
| Función `exigirSesion(VerificacionSesion, Set<String> publicas)` | `ManejadorPeticiones` | ~20 líneas; sin ella configurada, se comporta como ahora |
| Bloque `// --- CU23 ---` | `CodigoError` | 4 constantes |
| `SesionCliente.envolver(peticion)` al enviar | los 16 `Servicio*Socket` con su propio `enviar` | 1 línea cada uno; sin sesión devuelve la petición igual, así que las pruebas actuales no cambian |
| Registro de `OperacionesAcceso` y de la sesión | `Servidor.crear` | 3 líneas |
| Tabla `credencial` y cuentas de ejemplo | `01_esquema.sql` y `02_datos.sql` | — |
| Arranque en `PantallaAcceso`; tras entrar, se rellenan `radiodiagnostico.medico`, `.paciente` o `.usuario` con el `idUsuario` de la sesión | `AplicacionCliente` | Las fábricas no cambian |

## 4. Principios SOLID

| Principio | Decisión que justifica |
|---|---|
| **S** (responsabilidad única) | Cada clase hace una cosa: `AutenticacionService` decide si se entra, `HasheadorContrasenas` solo calcula y compara hashes, `SesionService` solo guarda sesiones, `CredencialDAO` solo accede a la tabla, `OperacionesAcceso` solo traduce mensajes y `GestorAccesoCliente` solo coordina la pantalla. La tabla `credencial` es de CU23 y la tabla `usuario`, de CU18: cada caso de uso cambia por una sola razón |
| **O** (abierto/cerrado) | Se añade la comprobación de sesión sin cambiar ninguna de las operaciones ya hechas: el sobre `SESION;token;…` se quita en `ManejadorPeticiones` y cada operación recibe los mismos campos que antes |
| **L** (sustitución de Liskov) | `ServicioAccesoSocket` y `ServicioAccesoEnMemoria` son intercambiables para el gestor, como en CU12. `CredencialDAO` y el DAO falso de las pruebas cumplen el mismo contrato de `ICredencialDAO` |
| **I** (segregación de interfaces) | `ManejadorPeticiones` solo necesita validar un token y por eso recibe `VerificacionSesion` (un método), no `ISesionService`; `AutenticacionService` solo necesita crear sesiones. CU18 podrá usar `VerificacionSesion` para conocer el rol sin depender del login |
| **D** (inversión de dependencias) | `AutenticacionService` depende de `ICredencialDAO`, `ISesionService` y `Clock`, no de JDBC ni del reloj del sistema; `ManejadorPeticiones` depende de `VerificacionSesion`; el gestor depende de `ServicioAcceso`. Se prueban con DAO y servicios falsos hechos a mano, sin Mockito |

## 5. Para el equipo antes de implementar

| A quién | Qué hay que acordar |
|---|---|
| Óscar (CU18) | Nombre y tipo de `usuario.id`, `identificador`, `rol` y `activo`; si `Rol` es un `enum` de `comun`; quién crea la contraseña de un usuario nuevo (`crearUsuario` de CU18 no la menciona); y que la comprobación de permisos de CU18 use `VerificacionSesion` y no una segunda comprobación de sesión |
| Alberto (CU17) | `AplicacionCliente` y `Servidor.crear` son de los dos: conviene integrar uno y rebasar el otro |
| Todos | El cambio de una línea en los 16 servicios por sockets y la nueva pantalla de arranque |
| Pablo (CU19) | La auditoría podrá leer `idUsuario` de la sesión |

## 6. Fuera de CU23 (cuestiones abiertas)

- Caducidad de la sesión por inactividad: no se pide en RF23; la sesión dura hasta `CERRAR_SESION` o hasta que se reinicia el servidor.
- Cifrado de la conexión: el protocolo de sockets es texto sin cifrar (DEC-039), así que la contraseña viaja en claro por la red. Hay que decirlo en la memoria final.
- Comprobar que el `idMedico` o el DNI de cada petición coincide con el de la sesión: lo cubre CU18 con los permisos; CU23 solo identifica.
