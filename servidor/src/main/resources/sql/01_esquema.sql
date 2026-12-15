-- ==============================================================
-- Esquema de la base de datos (DEC-031)
--   mysql -u radiodiagnostico -p radiodiagnostico < servidor/src/main/resources/sql/01_esquema.sql
--
-- Se puede ejecutar varias veces: no borra datos.
-- Cada caso de uso añade aquí sus tablas, en una sección propia.
-- Las pruebas del servidor ejecutan este mismo script sobre H2 (DEC-093),
-- así que solo se usa SQL compatible con H2 en modo MySQL.
-- ==============================================================

-- ---------------------------------------------------------------------
-- CU12 Gestionar pacientes (DEC-055)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS paciente (
    dni               CHAR(9)      NOT NULL,
    tarjeta_sanitaria CHAR(16)     NOT NULL,
    nombre            VARCHAR(50)  NOT NULL,
    apellidos         VARCHAR(100) NOT NULL,
    fecha_nacimiento  DATE         NULL,
    sexo              VARCHAR(6)   NULL,
    telefono          CHAR(9)      NOT NULL,
    correo            VARCHAR(100) NULL,
    direccion         VARCHAR(200) NULL,
    estado            VARCHAR(6)   NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT pk_paciente PRIMARY KEY (dni),
    CONSTRAINT uk_paciente_tarjeta UNIQUE (tarjeta_sanitaria),
    CONSTRAINT ck_paciente_sexo CHECK (sexo IN ('HOMBRE', 'MUJER')),
    CONSTRAINT ck_paciente_estado CHECK (estado IN ('ACTIVO', 'BAJA'))
);

-- ---------------------------------------------------------------------
-- CU13 Gestionar citas médicas (DEC-047, DEC-062 y DEC-066)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tipo_prueba (
    id                      INT          NOT NULL AUTO_INCREMENT,
    nombre                  VARCHAR(100) NOT NULL,
    duracion_minutos        INT          NOT NULL,
    preparacion             VARCHAR(500) NULL,
    requiere_contraste      BOOLEAN      NOT NULL DEFAULT FALSE,
    requiere_consentimiento BOOLEAN      NOT NULL DEFAULT FALSE,
    activo                  BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_tipo_prueba PRIMARY KEY (id),
    CONSTRAINT uk_tipo_prueba_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_prueba_duracion CHECK (duracion_minutos > 0)
);

-- Bases de datos creadas antes de CU06: el CREATE TABLE IF NOT EXISTS no añade las columnas
-- nuevas a una tabla que ya existe. Ejecutar una vez en MySQL (no en las pruebas H2):
-- ALTER TABLE tipo_prueba ADD COLUMN preparacion VARCHAR(500) NULL;
-- ALTER TABLE tipo_prueba ADD COLUMN requiere_contraste BOOLEAN NOT NULL DEFAULT FALSE;
-- ALTER TABLE tipo_prueba ADD COLUMN requiere_consentimiento BOOLEAN NOT NULL DEFAULT FALSE;
-- ALTER TABLE tipo_prueba ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS recurso (
    id     INT          NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    CONSTRAINT pk_recurso PRIMARY KEY (id),
    CONSTRAINT uk_recurso_nombre UNIQUE (nombre)
);

-- fin = inicio + duración. Se guarda para poder consultar los solapes directamente (DEC-066).
-- dni_paciente no lleva clave ajena para no atar el esquema de CU13 al de CU12: el servidor
-- comprueba que el paciente existe y está activo antes de guardar (DEC-064).
CREATE TABLE IF NOT EXISTS cita (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente       CHAR(9)      NOT NULL,
    id_tipo_prueba     INT          NOT NULL,
    id_recurso         INT          NOT NULL,
    inicio             DATETIME     NOT NULL,
    fin                DATETIME     NOT NULL,
    duracion_minutos   INT          NOT NULL,
    estado             VARCHAR(10)  NOT NULL DEFAULT 'PROGRAMADA',
    motivo_cancelacion VARCHAR(255) NULL,
    CONSTRAINT pk_cita PRIMARY KEY (id),
    CONSTRAINT fk_cita_tipo_prueba FOREIGN KEY (id_tipo_prueba) REFERENCES tipo_prueba (id),
    CONSTRAINT fk_cita_recurso FOREIGN KEY (id_recurso) REFERENCES recurso (id),
    CONSTRAINT ck_cita_duracion CHECK (duracion_minutos > 0),
    CONSTRAINT ck_cita_estado CHECK (estado IN ('PROGRAMADA', 'CANCELADA', 'REALIZADA')),
    INDEX idx_cita_recurso (id_recurso, inicio, fin),
    INDEX idx_cita_paciente (dni_paciente, inicio, fin)
);

-- ---------------------------------------------------------------------
-- CU06 Solicitar prueba diagnóstica (DEC-085)
-- ---------------------------------------------------------------------
-- dni_paciente e id_cita no llevan clave ajena para no atar el esquema al de CU12 y CU13:
-- el servidor comprueba el paciente antes de guardar y CU06 es la única que rellena id_cita.
CREATE TABLE IF NOT EXISTS solicitud (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente       CHAR(9)      NOT NULL,
    id_medico          VARCHAR(20)  NOT NULL,
    id_tipo_prueba     INT          NOT NULL,
    indicacion_clinica VARCHAR(500) NOT NULL,
    justificacion      VARCHAR(500) NOT NULL,
    prioridad          VARCHAR(10)  NOT NULL,
    fecha_solicitud    DATETIME     NOT NULL,
    estado             VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE_DE_CITAR',
    id_cita            BIGINT       NULL,
    CONSTRAINT pk_solicitud PRIMARY KEY (id),
    CONSTRAINT fk_solicitud_tipo_prueba FOREIGN KEY (id_tipo_prueba) REFERENCES tipo_prueba (id),
    CONSTRAINT uk_solicitud_cita UNIQUE (id_cita),
    CONSTRAINT ck_solicitud_prioridad CHECK (prioridad IN ('URGENTE', 'PREFERENTE', 'ORDINARIO')),
    CONSTRAINT ck_solicitud_estado CHECK (estado IN ('PENDIENTE_DE_CITAR', 'CITADA', 'REALIZADA', 'CANCELADA')),
    INDEX idx_solicitud_medico (id_medico, fecha_solicitud),
    INDEX idx_solicitud_paciente (dni_paciente),
    INDEX idx_solicitud_estado (estado)
);

-- ---------------------------------------------------------------------
-- CU10 Registrar realización de prueba (DEC-079)
-- ---------------------------------------------------------------------
-- id_solicitud es UNIQUE: una solicitud solo puede tener una prueba, aunque dos peticiones
-- lleguen a la vez (CA-05). Sin claves ajenas a solicitud (CU06), paciente (CU12) ni cita (CU13),
-- para no atar el esquema a los de otros casos de uso; el servidor comprueba todo antes de guardar.
CREATE TABLE IF NOT EXISTS prueba (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    id_solicitud           BIGINT        NOT NULL,
    dni_paciente           CHAR(9)       NOT NULL,
    id_medico              VARCHAR(20)   NOT NULL,
    estado                 VARCHAR(10)   NOT NULL,
    fecha_hora_realizacion DATETIME      NULL,
    observaciones          VARCHAR(1000) NULL,
    motivo_cancelacion     VARCHAR(255)  NULL,
    fecha_registro         DATETIME      NOT NULL,
    CONSTRAINT pk_prueba PRIMARY KEY (id),
    CONSTRAINT uk_prueba_solicitud UNIQUE (id_solicitud),
    CONSTRAINT ck_prueba_estado CHECK (estado IN ('REALIZADA', 'CANCELADA')),
    INDEX idx_prueba_medico (id_medico, fecha_registro),
    INDEX idx_prueba_paciente (dni_paciente)
);

CREATE TABLE IF NOT EXISTS incidencia (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    id_prueba   BIGINT       NOT NULL,
    tipo        VARCHAR(10)  NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    fecha_hora  DATETIME     NOT NULL,
    CONSTRAINT pk_incidencia PRIMARY KEY (id),
    CONSTRAINT fk_incidencia_prueba FOREIGN KEY (id_prueba) REFERENCES prueba (id),
    CONSTRAINT ck_incidencia_tipo CHECK (tipo IN ('TECNICA', 'PACIENTE', 'MATERIAL', 'OTRA')),
    INDEX idx_incidencia_prueba (id_prueba)
);

-- ---------------------------------------------------------------------
-- CU09 Gestionar informes (DEC-072)
-- id_prueba no lleva clave ajena para no atar el esquema de CU09 al de CU10: el servidor
-- comprueba que la prueba existe y es del médico antes de guardar (DEC-069).
-- El UNIQUE sobre id_prueba garantiza un único informe por prueba aunque dos médicos lo creen a la vez.
-- Los ficheros de las imágenes no están en la base de datos, sino en la carpeta indicada por
-- radiodiagnostico.imagenes (DEC-071).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS informe (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    id_prueba          BIGINT        NOT NULL,
    dni_paciente       CHAR(9)       NOT NULL,
    id_medico          VARCHAR(20)   NOT NULL,
    hallazgos          VARCHAR(4000) NOT NULL,
    conclusion         VARCHAR(1000) NOT NULL,
    estado             VARCHAR(10)   NOT NULL DEFAULT 'BORRADOR',
    fecha_creacion     DATETIME      NOT NULL,
    fecha_finalizacion DATETIME      NULL,
    CONSTRAINT pk_informe PRIMARY KEY (id),
    CONSTRAINT uk_informe_prueba UNIQUE (id_prueba),
    CONSTRAINT ck_informe_estado CHECK (estado IN ('BORRADOR', 'FINALIZADO')),
    INDEX idx_informe_paciente (dni_paciente),
    INDEX idx_informe_medico (id_medico)
);

CREATE TABLE IF NOT EXISTS imagen (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    id_prueba      BIGINT       NOT NULL,
    nombre_fichero VARCHAR(100) NOT NULL,
    formato        VARCHAR(3)   NOT NULL,
    tamano         INT          NOT NULL,
    fecha_alta     DATETIME     NOT NULL,
    CONSTRAINT pk_imagen PRIMARY KEY (id),
    CONSTRAINT ck_imagen_formato CHECK (formato IN ('JPG', 'PNG')),
    CONSTRAINT ck_imagen_tamano CHECK (tamano > 0),
    INDEX idx_imagen_prueba (id_prueba)
);

-- ---------------------------------------------------------------------
-- CU02 Enviar notificación (DEC-106)
-- dni_paciente no lleva clave ajena, como cita y solicitud: el servidor comprueba que el paciente
-- existe y está activo antes de guardar (DEC-064). id_origen es el informe (CU09) o la cita (CU13).
-- El UNIQUE sobre (tipo, id_origen) impide guardar dos veces el mismo aviso aunque dos revisiones
-- coincidan (RN-03).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notificacion (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente   CHAR(9)      NOT NULL,
    tipo           VARCHAR(20)  NOT NULL,
    id_origen      BIGINT       NOT NULL,
    asunto         VARCHAR(100) NOT NULL,
    mensaje        VARCHAR(500) NOT NULL,
    estado         VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE',
    intentos       INT          NOT NULL DEFAULT 0,
    fecha_creacion DATETIME     NOT NULL,
    fecha_envio    DATETIME     NULL,
    fecha_lectura  DATETIME     NULL,
    CONSTRAINT pk_notificacion PRIMARY KEY (id),
    CONSTRAINT uk_notificacion_origen UNIQUE (tipo, id_origen),
    CONSTRAINT ck_notificacion_tipo CHECK (tipo IN ('INFORME_DISPONIBLE', 'RECORDATORIO_CITA', 'PREPARACION_PRUEBA')),
    CONSTRAINT ck_notificacion_estado CHECK (estado IN ('PENDIENTE', 'ENVIADA', 'LEIDA')),
    CONSTRAINT ck_notificacion_intentos CHECK (intentos >= 0),
    INDEX idx_notificacion_paciente (dni_paciente, fecha_creacion)
);

-- ---------------------------------------------------------------------
-- CU01 Gestionar citas del paciente
-- Se integra sobre la tabla cita de CU13 sin alterar sus estados ni columnas:
--   - cita_estado_paciente registra el estado de gestión del paciente (CONFIRMADA o
--     CAMBIO_SOLICITADO) mientras la cita siga PROGRAMADA en CU13.
--   - solicitud_cambio registra las solicitudes de cambio de fecha/hora (FA-02).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cita_estado_paciente (
    id_cita             BIGINT      NOT NULL,
    estado_paciente     VARCHAR(20) NOT NULL,
    fecha_actualizacion DATETIME    NOT NULL,
    CONSTRAINT pk_cita_estado_paciente PRIMARY KEY (id_cita),
    CONSTRAINT fk_cep_cita FOREIGN KEY (id_cita) REFERENCES cita (id) ON DELETE CASCADE,
    CONSTRAINT ck_cep_estado CHECK (estado_paciente IN ('CONFIRMADA', 'CAMBIO_SOLICITADO'))
);

CREATE TABLE IF NOT EXISTS solicitud_cambio (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    id_cita          BIGINT       NOT NULL,
    nueva_fecha_hora DATETIME     NOT NULL,
    motivo_cambio    VARCHAR(250) NULL,
    fecha_solicitud  DATETIME     NOT NULL,
    CONSTRAINT pk_solicitud_cambio PRIMARY KEY (id),
    CONSTRAINT fk_solicitud_cambio_cita FOREIGN KEY (id_cita) REFERENCES cita (id) ON DELETE CASCADE,
    INDEX idx_solicitud_cambio_cita (id_cita)
);

-- ---------------------------------------------------------------------
-- CU22 Guardar estado de operaciones en curso
-- Guarda lo que un usuario lleva escrito de una operación compleja (alta de paciente, cita,
-- reprogramación de varias citas) hasta que la confirma o la descarta. Los datos van en una
-- columna con el formato del protocolo (n;campo;valor...) para poder añadir datos o tipos
-- de operación sin cambiar la tabla. id_usuario es provisional hasta CU23 (DEC-111).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS operacion_en_curso (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    id_usuario   VARCHAR(20)  NOT NULL,
    tipo         VARCHAR(30)  NOT NULL,
    datos        TEXT         NOT NULL,
    estado       VARCHAR(10)  NOT NULL DEFAULT 'EN_CURSO',
    resultado    VARCHAR(255) NOT NULL DEFAULT '',
    creada       DATETIME     NOT NULL,
    actualizada  DATETIME     NOT NULL,
    caduca       DATETIME     NOT NULL,
    CONSTRAINT pk_operacion_en_curso PRIMARY KEY (id),
    CONSTRAINT ck_operacion_tipo CHECK (tipo IN ('ALTA_PACIENTE', 'PROGRAMAR_CITA', 'REPROGRAMAR_CITAS')),
    CONSTRAINT ck_operacion_estado CHECK (estado IN ('EN_CURSO', 'CONFIRMADA', 'DESCARTADA')),
    INDEX idx_operacion_usuario (id_usuario, estado, actualizada)
);

-- ---------------------------------------------------------------------
-- CU14 Administrar agendas (DEC-121)
-- La agenda es diaria y de un único recurso de CU13. No lleva clave ajena a cita: la
-- integración es blanda (DEC-117) y, si no hay agenda, se aplica DEC-044.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS agenda (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    id_recurso    INT          NOT NULL,
    fecha         DATE         NOT NULL,
    apertura      TIME         NOT NULL,
    cierre        TIME         NOT NULL,
    estado        VARCHAR(10)  NOT NULL DEFAULT 'ABIERTA',
    observaciones VARCHAR(500) NULL,
    CONSTRAINT pk_agenda PRIMARY KEY (id),
    CONSTRAINT uk_agenda_recurso_fecha UNIQUE (id_recurso, fecha),
    CONSTRAINT fk_agenda_recurso FOREIGN KEY (id_recurso) REFERENCES recurso (id),
    CONSTRAINT ck_agenda_estado CHECK (estado IN ('ABIERTA', 'CERRADA')),
    CONSTRAINT ck_agenda_horario CHECK (apertura < cierre)
);

CREATE TABLE IF NOT EXISTS franja_agenda (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    id_agenda      BIGINT       NOT NULL,
    inicio         TIME         NOT NULL,
    fin            TIME         NOT NULL,
    estado         VARCHAR(10)  NOT NULL DEFAULT 'DISPONIBLE',
    motivo_bloqueo VARCHAR(255) NULL,
    CONSTRAINT pk_franja_agenda PRIMARY KEY (id),
    CONSTRAINT fk_franja_agenda_agenda FOREIGN KEY (id_agenda) REFERENCES agenda (id) ON DELETE CASCADE,
    CONSTRAINT ck_franja_agenda_estado CHECK (estado IN ('DISPONIBLE', 'BLOQUEADA')),
    CONSTRAINT ck_franja_agenda_horario CHECK (inicio < fin),
    INDEX idx_franja_agenda (id_agenda, inicio, fin)
);

-- ---------------------------------------------------------------------
-- CU15 Administrar listas de espera
-- Sin claves ajenas a solicitud (CU06), paciente (CU12) ni cita (CU13) para no
-- atar el esquema al de otros casos de uso; el servidor comprueba todo antes
-- de guardar a través de ISolicitudService, IPacienteService e ICitaService.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS lista_espera (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    id_solicitud            BIGINT       NOT NULL,
    dni_paciente            CHAR(9)      NOT NULL,
    id_tipo_prueba          INT          NOT NULL,
    prioridad               VARCHAR(10)  NOT NULL,
    fecha_entrada           DATETIME     NOT NULL,
    estado                  VARCHAR(10)  NOT NULL DEFAULT 'EN_ESPERA',
    motivo_cambio_prioridad VARCHAR(255) NULL,
    motivo_retirada         VARCHAR(255) NULL,
    id_cita_asignada        BIGINT       NULL,
    fecha_resolucion        DATETIME     NULL,
    observaciones           VARCHAR(500) NULL,
    CONSTRAINT pk_lista_espera PRIMARY KEY (id),
    CONSTRAINT fk_lista_espera_tipo_prueba FOREIGN KEY (id_tipo_prueba) REFERENCES tipo_prueba (id),
    CONSTRAINT ck_lista_espera_prioridad CHECK (prioridad IN ('URGENTE', 'PREFERENTE', 'ORDINARIO')),
    CONSTRAINT ck_lista_espera_estado CHECK (estado IN ('EN_ESPERA', 'ASIGNADA', 'RETIRADA')),
    INDEX idx_lista_espera_estado_prioridad (estado, prioridad, fecha_entrada),
    INDEX idx_lista_espera_solicitud (id_solicitud, estado),
    INDEX idx_lista_espera_paciente (dni_paciente)
);

-- ---------------------------------------------------------------------
-- CU07 Prescribir prueba de seguimiento
-- Especialización periódica de CU06. Sin claves ajenas a paciente (CU12) ni
-- solicitud (CU06) para no acoplar el esquema; el servidor valida a través de
-- IPacienteService, ICatalogoPruebas e ISolicitudService. La clave primaria
-- (id_seguimiento, numero_ciclo) en ciclo_seguimiento garantiza idempotencia (RN-08).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS prescripcion_seguimiento (
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente           CHAR(9)      NOT NULL,
    id_medico              VARCHAR(20)  NOT NULL,
    id_tipo_prueba         INT          NOT NULL,
    indicacion_clinica     VARCHAR(500) NOT NULL,
    justificacion          VARCHAR(500) NOT NULL,
    prioridad              VARCHAR(10)  NOT NULL,
    intervalo_periodicidad INT          NOT NULL,
    unidad_periodicidad    VARCHAR(10)  NOT NULL,
    fecha_primera_revision DATE         NOT NULL,
    fecha_proxima_revision DATE         NULL,
    fecha_fin              DATE         NULL,
    max_revisiones         INT          NULL,
    revisiones_generadas   INT          NOT NULL DEFAULT 0,
    fecha_prescripcion     DATETIME     NOT NULL,
    estado                 VARCHAR(12)  NOT NULL DEFAULT 'ACTIVO',
    motivo_finalizacion    VARCHAR(255) NULL,
    fecha_finalizacion     DATETIME     NULL,
    CONSTRAINT pk_prescripcion_seguimiento PRIMARY KEY (id),
    CONSTRAINT fk_seguimiento_tipo_prueba FOREIGN KEY (id_tipo_prueba) REFERENCES tipo_prueba (id),
    CONSTRAINT ck_seguimiento_prioridad CHECK (prioridad IN ('URGENTE', 'PREFERENTE', 'ORDINARIO')),
    CONSTRAINT ck_seguimiento_unidad CHECK (unidad_periodicidad IN ('DIAS', 'SEMANAS', 'MESES', 'ANOS')),
    CONSTRAINT ck_seguimiento_estado CHECK (estado IN ('ACTIVO', 'FINALIZADO')),
    CONSTRAINT ck_seguimiento_intervalo CHECK (intervalo_periodicidad > 0),
    CONSTRAINT ck_seguimiento_revisiones CHECK (revisiones_generadas >= 0),
    INDEX idx_seguimiento_medico_estado (id_medico, estado, fecha_proxima_revision),
    INDEX idx_seguimiento_activos_fecha (estado, fecha_proxima_revision),
    INDEX idx_seguimiento_paciente (dni_paciente)
);

CREATE TABLE IF NOT EXISTS ciclo_seguimiento (
    id_seguimiento   BIGINT   NOT NULL,
    numero_ciclo     INT      NOT NULL,
    fecha_prevista   DATE     NOT NULL,
    id_solicitud     BIGINT   NOT NULL,
    fecha_generacion DATETIME NOT NULL,
    CONSTRAINT pk_ciclo_seguimiento PRIMARY KEY (id_seguimiento, numero_ciclo),
    CONSTRAINT fk_ciclo_seguimiento FOREIGN KEY (id_seguimiento) REFERENCES prescripcion_seguimiento (id) ON DELETE CASCADE,
    CONSTRAINT ck_ciclo_numero CHECK (numero_ciclo >= 1)
);

-- ---------------------------------------------------------------------
-- CU04 Registrar incidencias y encuestas (DEC-141)
-- dni_paciente e id_prueba no llevan clave ajena, como notificacion y prueba: el servidor comprueba
-- que el paciente existe y está activo (DEC-064) y que la prueba es suya y está realizada.
-- El UNIQUE sobre id_prueba garantiza una sola encuesta por prueba aunque dos envíos coincidan (RN-06).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS incidencia_paciente (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente CHAR(9)      NOT NULL,
    categoria    VARCHAR(15)  NOT NULL,
    id_prueba    BIGINT       NULL,
    descripcion  VARCHAR(500) NOT NULL,
    fecha_hora   DATETIME     NOT NULL,
    CONSTRAINT pk_incidencia_paciente PRIMARY KEY (id),
    CONSTRAINT ck_incidencia_paciente_categoria CHECK (categoria IN ('ATENCION', 'ESPERA', 'INSTALACIONES', 'ADMINISTRATIVA', 'OTRA')),
    INDEX idx_incidencia_paciente (dni_paciente, fecha_hora)
);

CREATE TABLE IF NOT EXISTS encuesta_satisfaccion (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    dni_paciente  CHAR(9)      NOT NULL,
    id_prueba     BIGINT       NOT NULL,
    trato         INT          NOT NULL,
    espera        INT          NOT NULL,
    instalaciones INT          NOT NULL,
    comentario    VARCHAR(500) NULL,
    fecha_hora    DATETIME     NOT NULL,
    CONSTRAINT pk_encuesta_satisfaccion PRIMARY KEY (id),
    CONSTRAINT uk_encuesta_prueba UNIQUE (id_prueba),
    CONSTRAINT ck_encuesta_trato CHECK (trato BETWEEN 1 AND 5),
    CONSTRAINT ck_encuesta_espera CHECK (espera BETWEEN 1 AND 5),
    CONSTRAINT ck_encuesta_instalaciones CHECK (instalaciones BETWEEN 1 AND 5),
    INDEX idx_encuesta_paciente (dni_paciente)
);

-- ---------------------------------------------------------------------
-- CU17 Configurar parámetros del sistema (DEC-151)
-- Horario general del centro: uno o más tramos de apertura por día de la semana (1 = lunes ... 7 = domingo).
-- Un día sin filas es un día cerrado. Los tipos de prueba usan la tabla tipo_prueba, sin cambios.
-- Los tramos de un día no se solapan: lo comprueba el servicio dentro de una transacción.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS horario_centro (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    dia_semana INT      NOT NULL,
    apertura   TIME     NOT NULL,
    cierre     TIME     NOT NULL,
    CONSTRAINT pk_horario_centro PRIMARY KEY (id),
    CONSTRAINT uk_horario_centro UNIQUE (dia_semana, apertura),
    CONSTRAINT ck_horario_centro_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_centro_tramo CHECK (apertura < cierre)
);

-- ---------------------------------------------------------------------
-- CU20 Integrar sistemas hospitalarios (DEC-157)
-- Sistemas externos (historia clínica electrónica, admisión y RIS/PACS) con los que se integra el sistema.
-- No se borran: se desactivan. estado_conexion y ultima_prueba guardan la última prueba de conexión.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sistema_externo (
    id              INT          NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(100) NOT NULL,
    tipo            VARCHAR(20)  NOT NULL,
    direccion       VARCHAR(255) NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    estado_conexion VARCHAR(20)  NOT NULL DEFAULT 'SIN_PROBAR',
    ultima_prueba   DATETIME     NULL,
    CONSTRAINT pk_sistema_externo PRIMARY KEY (id),
    CONSTRAINT uk_sistema_externo_nombre UNIQUE (nombre),
    CONSTRAINT ck_sistema_externo_tipo CHECK (tipo IN ('HCE', 'ADMISION', 'RIS_PACS')),
    CONSTRAINT ck_sistema_externo_estado CHECK (estado_conexion IN ('SIN_PROBAR', 'CORRECTA', 'FALLIDA'))
);

-- ---------------------------------------------------------------------
-- CU23 Autenticarse (DEC-160, DEC-161 y DEC-163)
-- usuario: identificador, rol y si está activo es lo que hace falta para entrar; CU18 añade el nombre
-- completo y la fecha de alta (RN-03). El identificador es el idMedico, el DNI del paciente o el
-- idUsuario provisional (DEC-072, DEC-099 y DEC-111).
-- credencial: hash PBKDF2-HMAC-SHA256 y sal en Base64 (nunca la contraseña), con los fallos seguidos y
-- hasta cuándo está bloqueada la cuenta (5 fallos = 15 minutos).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuario (
    id              VARCHAR(20)  NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL DEFAULT '',
    rol             VARCHAR(20)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_alta      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('PACIENTE', 'MEDICO', 'ADMINISTRATIVO', 'ADMINISTRADOR'))
);

CREATE TABLE IF NOT EXISTS credencial (
    id_usuario        VARCHAR(20) NOT NULL,
    hash              VARCHAR(64) NOT NULL,
    sal               VARCHAR(32) NOT NULL,
    intentos_fallidos INT         NOT NULL DEFAULT 0,
    bloqueado_hasta   TIMESTAMP   NULL,
    CONSTRAINT pk_credencial PRIMARY KEY (id_usuario),
    CONSTRAINT fk_credencial_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id),
    CONSTRAINT ck_credencial_intentos CHECK (intentos_fallidos >= 0)
);

-- ---------------------------------------------------------------------
-- CU19 Auditar actividades (DEC-169)
-- Registro append-only: la aplicacion solo hace INSERT y SELECT; no hay UPDATE ni DELETE.
-- Sin claves ajenas: el evento debe sobrevivir a las bajas y guarda solo identificadores.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auditoria (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    fecha_hora            DATETIME     NOT NULL,
    id_usuario            VARCHAR(20)  NOT NULL,
    rol                   VARCHAR(30)  NOT NULL,
    operacion             VARCHAR(40)  NOT NULL,
    descripcion_operacion VARCHAR(120) NOT NULL DEFAULT '',
    modulo                VARCHAR(10)  NOT NULL,
    entidad               VARCHAR(30)  NOT NULL DEFAULT '',
    id_entidad            VARCHAR(40)  NOT NULL DEFAULT '',
    paciente              VARCHAR(20)  NOT NULL DEFAULT '',
    resultado             VARCHAR(10)  NOT NULL,
    motivo                VARCHAR(255) NOT NULL DEFAULT '',
    detalle               VARCHAR(255) NOT NULL DEFAULT '',
    acceso_clinico        BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_auditoria PRIMARY KEY (id),
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('EXITO', 'FALLO', 'DENEGADO')),
    INDEX idx_auditoria_fecha (fecha_hora),
    INDEX idx_auditoria_usuario (id_usuario, fecha_hora),
    INDEX idx_auditoria_modulo (modulo, fecha_hora),
    INDEX idx_auditoria_paciente (paciente, fecha_hora),
    INDEX idx_auditoria_acceso (acceso_clinico, fecha_hora)
);

-- ---------------------------------------------------------------------
-- CU18 Gestionar roles y permisos
-- Reutiliza la tabla usuario (id, rol, activo) y el enum Rol de CU23 (DEC-160).
-- Añade el catálogo de permisos del sistema y la matriz de asignación rol_permiso.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS permiso (
    codigo      VARCHAR(40)  NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    modulo_cu   VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_permiso PRIMARY KEY (codigo)
);

CREATE TABLE IF NOT EXISTS rol_permiso (
    rol            VARCHAR(20) NOT NULL,
    codigo_permiso VARCHAR(40) NOT NULL,
    CONSTRAINT pk_rol_permiso PRIMARY KEY (rol, codigo_permiso),
    CONSTRAINT fk_rol_permiso_permiso FOREIGN KEY (codigo_permiso) REFERENCES permiso (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_rol_permiso_rol CHECK (rol IN ('PACIENTE', 'MEDICO', 'ADMINISTRATIVO', 'ADMINISTRADOR'))
);
