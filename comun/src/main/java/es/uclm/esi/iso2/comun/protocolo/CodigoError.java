package es.uclm.esi.iso2.comun.protocolo;

/**
 * Códigos de error del protocolo (DEC-057).
 *
 * <p>Reglas para añadir códigos (acordadas por el equipo): cada caso de uso tiene su bloque, con un
 * comentario {@code // --- CUxx ---}, y añade sus códigos solo en él, una constante por línea. Cada
 * constante termina en coma, también la última, para que añadir un código no modifique líneas de
 * otros. Si hay un conflicto al integrar, se conservan los códigos de las dos partes.</p>
 */
public enum CodigoError {

    // --- Generales (de cualquier caso de uso) ---
    /** Falta un campo obligatorio. La respuesta indica el campo. */
    CAMPO_OBLIGATORIO,
    /** Un campo no tiene un formato válido. La respuesta indica el campo. */
    CAMPO_NO_VALIDO,
    /** Operación desconocida o número de campos incorrecto. */
    PETICION_NO_VALIDA,
    /** Fallo interno del servidor, por ejemplo de la base de datos. */
    ERROR_INTERNO,
    /** Solo lo genera el cliente: no se ha podido conectar con el servidor (FA-08). */
    SIN_CONEXION,
    /** Solo lo genera el cliente: el servidor ha respondido algo que no sigue el protocolo. */
    RESPUESTA_NO_VALIDA,

    // --- CU12 ---
    /** Ya existe un paciente con ese DNI/NIE (RN-01). */
    DNI_DUPLICADO,
    /** Ya existe un paciente con ese número de tarjeta sanitaria. */
    TARJETA_DUPLICADA,
    /** No existe ningún paciente con ese DNI/NIE. */
    PACIENTE_NO_ENCONTRADO,
    /** El paciente está dado de baja: no se puede modificar ni dar de baja otra vez. */
    PACIENTE_DE_BAJA,

    // --- CU06 ---
    /** No existe ningún tipo de prueba con ese identificador (RN-03, CA-04). */
    TIPO_PRUEBA_NO_ENCONTRADO,
    /** El tipo de prueba existe pero no está activo (RN-03, CA-04). */
    TIPO_PRUEBA_INACTIVO,
    /** No existe ninguna solicitud con ese identificador (DEC-084). */
    SOLICITUD_NO_ENCONTRADA,
    /** La solicitud no está en un estado que permita el cambio (DEC-087). */
    SOLICITUD_NO_MODIFICABLE,

    // --- CU13 ---
    /** El inicio de la cita es anterior al momento actual (RN-02). */
    FECHA_PASADA,
    /** La cita no empieza y termina de lunes a viernes entre las 08:00 y las 20:00 (RN-03, DEC-044). */
    FUERA_DE_HORARIO,
    /** Choca con otra cita PROGRAMADA del mismo recurso (RN-04). La respuesta indica su id. */
    SOLAPE_RECURSO,
    /** Choca con otra cita PROGRAMADA del mismo paciente (RN-05). La respuesta indica su id. */
    SOLAPE_PACIENTE,
    /** No existe ninguna cita con ese identificador. */
    CITA_NO_ENCONTRADA,
    /** La cita no está PROGRAMADA o, al reprogramar o cancelar, ya ha empezado (RN-08). */
    CITA_NO_MODIFICABLE,

    // --- CU10 ---
    /** La fecha de realización de la prueba es posterior al momento actual (CA-09). */
    FECHA_FUTURA,
    /** La solicitud es de un paciente que no es del médico (RN-02, CA-04). */
    SOLICITUD_NO_PERMITIDA,
    /** La solicitud no tiene una cita PROGRAMADA (CA-03). */
    SOLICITUD_SIN_CITA,
    /** La solicitud ya tiene una prueba registrada (CA-05). La respuesta indica su id. */
    PRUEBA_YA_EXISTE,

    // --- CU09 ---
    /** No existe la prueba. */
    PRUEBA_NO_ENCONTRADA,
    /** La prueba no está realizada (RN-01). */
    PRUEBA_NO_REALIZADA,
    /** La prueba no es de un paciente del médico (RN-02). */
    PRUEBA_NO_PERMITIDA,
    /** Ya hay un informe para esa prueba (RN-03). El detalle del error es su identificador. */
    INFORME_YA_EXISTE,
    /** No existe el informe, o no es de un paciente del médico. */
    INFORME_NO_ENCONTRADO,
    /** El informe está finalizado y no se puede modificar (RN-05). */
    INFORME_NO_EDITABLE,
    /** El formato de la imagen no es JPG ni PNG. */
    IMAGEN_FORMATO_NO_VALIDO,
    /** La imagen supera el tamaño máximo (5 MB). */
    IMAGEN_DEMASIADO_GRANDE,
    /** La imagen está registrada, pero su fichero no existe. */
    IMAGEN_NO_DISPONIBLE,

    // --- CU01 ---
    /** La cita no pertenece al paciente autenticado (RN-01). */
    CITA_NO_AUTORIZADA,
    /** No hay hueco disponible para la especialidad y facultativo en la fecha y hora propuestas (FE-03). */
    SIN_DISPONIBILIDAD,

    // --- CU02 ---
    /** No existe la notificación, o no es del paciente que la consulta (FA-08, RN-07). */
    NOTIFICACION_NO_ENCONTRADA,

    // --- CU22 ---
    /** No existe la operación en curso, o no es del usuario que la pide (RN-02, DEC-111). */
    OPERACION_NO_ENCONTRADA,
    /** La operación en curso lleva más de 24 horas sin actividad y ya no se puede usar (RN-04, DEC-110). */
    OPERACION_CADUCADA,
    /** La operación ya se confirmó o se descartó, y no se puede cambiar, confirmar ni descartar (RN-05). */
    OPERACION_NO_EN_CURSO,

    // --- CU14 ---
    /** Ya existe una agenda para ese recurso y fecha (DEC-119). */
    AGENDA_YA_EXISTE,
    /** No existe ninguna agenda con ese identificador, recurso y fecha (DEC-119). */
    AGENDA_NO_ENCONTRADA,
    /** La agenda está cerrada y no admite cambios ni citas (DEC-119). */
    AGENDA_CERRADA,
    /** La franja se solapa con otra de la misma agenda (DEC-119). */
    FRANJA_SOLAPADA,
    /** No existe la franja en esa agenda (DEC-119). */
    FRANJA_NO_ENCONTRADA,
    /** La cita no cabe entera en una única franja disponible de la agenda (DEC-122). */
    FUERA_DE_AGENDA,

    // --- CU15 ---
    /** No existe ninguna entrada de lista de espera con ese identificador (FA-06). */
    ENTRADA_ESPERA_NO_ENCONTRADA,
    /** Ya existe una entrada EN_ESPERA para la misma solicitud (RN-03, FA-03). */
    ENTRADA_ESPERA_DUPLICADA,
    /** La entrada está ASIGNADA o RETIRADA y es de solo lectura (RN-09, FA-06). */
    ENTRADA_ESPERA_NO_MODIFICABLE,
    /** La nueva prioridad coincide con la prioridad actual (RN-05, FA-05). */
    PRIORIDAD_SIN_CAMBIO,
    /** No hay huecos disponibles para el recurso y rango de fechas elegidos (FA-07). */
    SIN_HUECOS_DISPONIBLES,

    // --- CU07 ---
    /** No existe ninguna prescripción de seguimiento con ese identificador o pertenece a otro médico (FA-10). */
    SEGUIMIENTO_NO_ENCONTRADO,
    /** El seguimiento ya está FINALIZADO y es de solo lectura (RN-10, FA-10). */
    SEGUIMIENTO_NO_MODIFICABLE,
    /** La unidad o el intervalo de periodicidad no están dentro de los rangos permitidos (RN-04, FA-04). */
    PERIODICIDAD_NO_VALIDA,
    /** La fecha de primera revisión, la fecha fin o el número máximo de revisiones no son válidos (RN-05, FA-05). */
    VIGENCIA_NO_VALIDA,

    // --- CU04 ---
    /** Ya hay una encuesta de ese paciente para esa prueba; solo se puede valorar una vez (RN-06, DEC-139). */
    ENCUESTA_YA_EXISTE,

    // --- CU17 ---
    /** Ya hay un tipo de prueba con ese nombre, sin distinguir mayúsculas (RN-03, DEC-149). */
    TIPO_PRUEBA_DUPLICADO,
    /** Dos tramos del mismo día del horario del centro se solapan (RN-07, DEC-148). */
    HORARIO_SOLAPADO,

    // --- CU20 ---
    /** No existe ningún sistema externo con ese identificador (FA-05, DEC-154). */
    SISTEMA_EXTERNO_NO_ENCONTRADO,
    /** Ya hay un sistema externo con ese nombre, sin distinguir mayúsculas (RN-02, DEC-154). */
    SISTEMA_EXTERNO_DUPLICADO,
    /** El sistema externo está desactivado y no se puede probar su conexión (RN-05, DEC-154). */
    SISTEMA_EXTERNO_INACTIVO,

    // --- CU23 ---
    /** El identificador no existe o la contraseña no coincide; no se dice cuál (RN-02, DEC-160). */
    CREDENCIALES_INCORRECTAS,
    /** La cuenta está bloqueada por intentos fallidos; el detalle son los minutos que faltan (RN-03). */
    CUENTA_BLOQUEADA,
    /** La contraseña es correcta pero el usuario está desactivado (RN-06). */
    CUENTA_DESACTIVADA,
    /** No hay sesión o el token no es válido, o la sesión se ha cerrado (DEC-162). */
    SESION_NO_VALIDA,

    // --- CU24 ---
    /** Ya hay una copia de seguridad en curso en el servidor (RN-04, DEC-166). */
    COPIA_EN_CURSO,
    /** No se ha podido crear la copia; el detalle es un {@code MotivoFalloCopia} (DEC-167). */
    COPIA_FALLIDA,

    // --- CU18 / CU19 ---
    /**
     * El usuario no existe, está inactivo o su rol no posee el permiso requerido (CU18); o la sesión
     * no tiene rol administrador para consultar la auditoría (CU19, FA-05, DEC-169).
     */
    ACCESO_DENEGADO,

    // --- CU18 ---
    /** Ya existe un usuario con ese identificador (RN-04, FA-02). */
    USUARIO_DUPLICADO,
    /** No existe ningún usuario con ese identificador (FA-03). */
    USUARIO_NO_ENCONTRADO,
    /** El rol indicado no existe en el sistema (RN-05, FA-04). */
    ROL_NO_ENCONTRADO,
    /** Algún código de permiso no pertenece al catálogo del sistema (RN-07, FA-04). */
    PERMISO_NO_ENCONTRADO,
    /** No se puede desactivar ni cambiar de rol al último administrador activo (RN-06, FA-05). */
    ULTIMO_ADMINISTRADOR,
    /** No se puede revocar el permiso protegido GESTIONAR_ROLES_PERMISOS del rol ADMINISTRADOR (RN-08, FA-06). */
    PERMISO_PROTEGIDO,

    // --- CU19 ---
    /** No existe ningún evento de auditoría con ese identificador (CA-07, DEC-169). */
    EVENTO_NO_ENCONTRADO,
}
