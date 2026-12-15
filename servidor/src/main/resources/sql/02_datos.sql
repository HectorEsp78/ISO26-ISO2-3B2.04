-- ==============================================================
-- Datos de ejemplo para desarrollo y pruebas manuales (DEC-031)
--   mysql -u radiodiagnostico -p radiodiagnostico < servidor/src/main/resources/sql/02_datos.sql
--
-- Se puede ejecutar varias veces: los registros que ya existen se ignoran.
-- Son los mismos pacientes que el modo sin servidor del cliente.
-- ==============================================================

-- ---------------------------------------------------------------------
-- CU12 Gestionar pacientes
-- ---------------------------------------------------------------------
INSERT IGNORE INTO paciente
    (dni, tarjeta_sanitaria, nombre, apellidos, fecha_nacimiento, sexo, telefono, correo, direccion, estado)
VALUES
    ('12345678Z', 'CMCM000000000001', 'Lucía', 'García Martín', '1985-04-12', 'MUJER', '600111222',
     'lucia.garcia@example.com', 'C/ Mayor 1, Ciudad Real', 'ACTIVO'),
    ('X1234567L', 'CMCM000000000002', 'Ahmed', 'El Idrissi', '1990-11-30', 'HOMBRE', '699333444',
     NULL, NULL, 'ACTIVO'),
    ('87654321X', 'CMCM000000000003', 'Antonio', 'López Ruiz', '1948-02-01', 'HOMBRE', '926555666',
     NULL, 'Avda. de la Mancha 5, Toledo', 'BAJA');

-- ---------------------------------------------------------------------
-- CU13 Gestionar citas médicas: catálogo de ejemplo (DEC-047).
-- Valores inventados para desarrollo, no son un catálogo clínico real.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO tipo_prueba
    (id, nombre, duracion_minutos, preparacion, requiere_contraste, requiere_consentimiento, activo)
VALUES
    (1, 'Radiografía de tórax', 15, 'No requiere preparación', FALSE, FALSE, TRUE),
    (2, 'Ecografía abdominal', 30, 'Ayuno de 6 horas', FALSE, FALSE, TRUE),
    (3, 'Mamografía', 20, 'No usar desodorante el día de la prueba', FALSE, FALSE, TRUE),
    (4, 'TAC craneal', 30, 'Retirar objetos metálicos', TRUE, TRUE, TRUE),
    (5, 'Resonancia magnética de rodilla', 45, 'Retirar objetos metálicos', FALSE, TRUE, TRUE);

INSERT IGNORE INTO recurso (id, nombre)
VALUES
    (1, 'Sala de rayos X 1'),
    (2, 'Ecógrafo 1'),
    (3, 'Mamógrafo 1'),
    (4, 'TAC 1'),
    (5, 'Resonancia 1');

-- ---------------------------------------------------------------------
-- CU14 Administrar agendas: agenda de ejemplo (DEC-121).
-- ---------------------------------------------------------------------
INSERT IGNORE INTO agenda (id, id_recurso, fecha, apertura, cierre, estado, observaciones)
VALUES
    (1, 1, '2026-12-09', '08:00', '20:00', 'ABIERTA', 'Jornada de ejemplo');

INSERT IGNORE INTO franja_agenda (id, id_agenda, inicio, fin, estado, motivo_bloqueo)
VALUES
    (1, 1, '08:00', '10:00', 'DISPONIBLE', NULL),
    (2, 1, '10:00', '11:00', 'BLOQUEADA', 'Mantenimiento'),
    (3, 1, '11:00', '14:00', 'DISPONIBLE', NULL),
    (4, 1, '14:00', '15:00', 'BLOQUEADA', 'Comida'),
    (5, 1, '15:00', '20:00', 'DISPONIBLE', NULL);

-- ---------------------------------------------------------------------
-- CU17 Configurar parámetros del sistema: horario general del centro (DEC-151).
-- De lunes a viernes de 08:00 a 20:00, el mismo horario provisional de CU13 (DEC-044).
-- ---------------------------------------------------------------------
INSERT IGNORE INTO horario_centro (id, dia_semana, apertura, cierre)
VALUES
    (1, 1, '08:00', '20:00'),
    (2, 2, '08:00', '20:00'),
    (3, 3, '08:00', '20:00'),
    (4, 4, '08:00', '20:00'),
    (5, 5, '08:00', '20:00');

-- ---------------------------------------------------------------------
-- CU20 Integrar sistemas hospitalarios: sistemas externos de ejemplo (DEC-157).
-- Todos son simulados (DEC-155). El dominio .invalid es el que el simulador trata como «no responde».
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sistema_externo (id, nombre, tipo, direccion, activo, estado_conexion, ultima_prueba)
VALUES
    (1, 'Historia clínica del hospital', 'HCE', 'https://hce.hospital.example/fhir', TRUE, 'SIN_PROBAR', NULL),
    (2, 'Admisión del hospital', 'ADMISION', 'mllp://admision.hospital.example:2575', TRUE, 'SIN_PROBAR', NULL),
    (3, 'PACS de radiología', 'RIS_PACS', 'dicom://pacs.hospital.example:104', TRUE, 'SIN_PROBAR', NULL),
    (4, 'PACS antiguo', 'RIS_PACS', 'dicom://pacs-antiguo.invalid:104', FALSE, 'SIN_PROBAR', NULL);

-- ---------------------------------------------------------------------
-- CU23 Autenticarse: usuarios de ejemplo (DEC-161). Solo para desarrollo: todos tienen la contraseña
-- Radio2026! y baja1 está desactivado. El identificador de la paciente es su DNI, que es con el que el
-- cliente consulta sus datos (CU01 a CU05). Los hashes son PBKDF2-HMAC-SHA256 con 600 000 iteraciones.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO usuario (id, nombre_completo, rol, activo)
VALUES
    ('recepcion1', 'Personal de recepción', 'ADMINISTRATIVO', TRUE),
    ('medico1', 'Médico de ejemplo', 'MEDICO', TRUE),
    ('baja1', 'Usuario dado de baja', 'ADMINISTRATIVO', FALSE),
    ('admin1', 'Administrador del sistema', 'ADMINISTRADOR', TRUE),
    ('12345678Z', 'Lucía García Martín', 'PACIENTE', TRUE),
    ('recepcion1', 'Personal de recepción', 'ADMINISTRATIVO', TRUE),
    ('medico1', 'Médico de ejemplo', 'MEDICO', TRUE),
    ('baja1', 'Usuario dado de baja', 'ADMINISTRATIVO', FALSE);

INSERT IGNORE INTO credencial (id_usuario, hash, sal)
VALUES
    ('admin1', 'JNz5Ncd3b7HDzECOVWqocO1ijJdizOPAPEF8pXK3LpY=', 'c2FsLWFkbWluMS1DVTIzIQ=='),
    ('recepcion1', 'iHNwA0+5larRA/A1fbWpr/LDVDXhPyE+uwmEi7PZiNs=', 'c2FsLXJlY2VwMS1DVTIzIQ=='),
    ('medico1', 'nvjiTAMSc5gPF2PwrQtIo8XDKpv1PP5BIpAMqMOQRKQ=', 'c2FsLW1lZGljbzEtQ1UyMw=='),
    ('baja1', 'sY2mWe0M99CBJT3b9OXXYBxG/TDymKOarEXS1coefOM=', 'c2FsLWJhamExLUNVMjMhIQ=='),
    ('12345678Z', 'NQuD5GIirmyzHgDaukpOwtcAzqhkJjD8dOh3cx5dG7o=', 'c2FsLXBhY2llbjEtQ1UyMw==');

-- ---------------------------------------------------------------------
-- CU18 Gestionar roles y permisos: catálogo inicial de permisos y matriz por rol.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO permiso (codigo, descripcion, modulo_cu)
VALUES
    ('GESTIONAR_MIS_CITAS', 'Consultar, confirmar, reprogramar o cancelar citas propias', 'CU01'),
    ('CONSULTAR_NOTIFICACIONES', 'Consultar y abrir notificaciones propias', 'CU02'),
    ('CONSULTAR_HISTORIAL', 'Consultar el historial de pruebas diagnósticas realizadas', 'CU03'),
    ('REGISTRAR_OPINION', 'Registrar incidencias y encuestas de satisfacción', 'CU04'),
    ('CONSULTAR_MIS_SEGUIMIENTOS', 'Consultar pruebas de seguimiento propias', 'CU05'),
    ('SOLICITAR_PRUEBAS', 'Solicitar pruebas diagnósticas para pacientes activos', 'CU06'),
    ('PRESCRIBIR_SEGUIMIENTOS', 'Prescribir, consultar y finalizar pruebas de seguimiento', 'CU07'),
    ('GESTIONAR_SOLICITUDES', 'Consultar y gestionar el estado de solicitudes propias', 'CU08'),
    ('GESTIONAR_INFORMES', 'Crear, editar, finalizar y consultar informes e imágenes', 'CU09'),
    ('REGISTRAR_PRUEBAS', 'Registrar realización de pruebas e incidencias', 'CU10'),
    ('CONSULTAR_ESTADISTICAS', 'Consultar estadísticas de solicitudes y seguimiento', 'CU11'),
    ('GESTIONAR_PACIENTES', 'Dar de alta, modificar, buscar y dar de baja pacientes', 'CU12'),
    ('GESTIONAR_CITAS', 'Asignar, reprogramar y cancelar citas médicas', 'CU13'),
    ('ADMINISTRAR_AGENDAS', 'Consultar y administrar agendas y disponibilidad', 'CU14'),
    ('ADMINISTRAR_LISTAS_ESPERA', 'Gestionar listas de espera, prioridades y huecos', 'CU15'),
    ('GENERAR_INFORMES_OPERATIVOS', 'Generar informes operativos de ocupación, esperas y cancelaciones', 'CU16'),
    ('GUARDAR_OPERACIONES_EN_CURSO', 'Guardar, recuperar y confirmar operaciones en curso', 'CU22'),
    ('CONFIGURAR_PARAMETROS', 'Configurar tipos de prueba y horario general del centro', 'CU17'),
    ('GESTIONAR_ROLES_PERMISOS', 'Gestionar usuarios, roles y matriz de permisos (protegido)', 'CU18'),
    ('AUDITAR_ACTIVIDADES', 'Consultar el registro de auditoría de actividades', 'CU19'),
    ('INTEGRAR_SISTEMAS', 'Gestionar integraciones con sistemas hospitalarios externos', 'CU20'),
    ('GENERAR_ESTADISTICAS_GLOBALES', 'Generar estadísticas globales del sistema', 'CU21'),
    ('CREAR_COPIA_SEGURIDAD', 'Crear y listar copias de seguridad de la base de datos', 'CU24');

INSERT IGNORE INTO rol_permiso (rol, codigo_permiso)
VALUES
    ('PACIENTE', 'GESTIONAR_MIS_CITAS'),
    ('PACIENTE', 'CONSULTAR_NOTIFICACIONES'),
    ('PACIENTE', 'CONSULTAR_HISTORIAL'),
    ('PACIENTE', 'REGISTRAR_OPINION'),
    ('PACIENTE', 'CONSULTAR_MIS_SEGUIMIENTOS'),
    ('MEDICO', 'SOLICITAR_PRUEBAS'),
    ('MEDICO', 'PRESCRIBIR_SEGUIMIENTOS'),
    ('MEDICO', 'GESTIONAR_SOLICITUDES'),
    ('MEDICO', 'GESTIONAR_INFORMES'),
    ('MEDICO', 'REGISTRAR_PRUEBAS'),
    ('MEDICO', 'CONSULTAR_ESTADISTICAS'),
    ('MEDICO', 'ADMINISTRAR_AGENDAS'),
    ('ADMINISTRATIVO', 'GESTIONAR_PACIENTES'),
    ('ADMINISTRATIVO', 'GESTIONAR_CITAS'),
    ('ADMINISTRATIVO', 'ADMINISTRAR_AGENDAS'),
    ('ADMINISTRATIVO', 'ADMINISTRAR_LISTAS_ESPERA'),
    ('ADMINISTRATIVO', 'GENERAR_INFORMES_OPERATIVOS'),
    ('ADMINISTRATIVO', 'GUARDAR_OPERACIONES_EN_CURSO'),
    ('ADMINISTRADOR', 'CONFIGURAR_PARAMETROS'),
    ('ADMINISTRADOR', 'GESTIONAR_ROLES_PERMISOS'),
    ('ADMINISTRADOR', 'AUDITAR_ACTIVIDADES'),
    ('ADMINISTRADOR', 'INTEGRAR_SISTEMAS'),
    ('ADMINISTRADOR', 'GENERAR_ESTADISTICAS_GLOBALES'),
    ('ADMINISTRADOR', 'CREAR_COPIA_SEGURIDAD');
