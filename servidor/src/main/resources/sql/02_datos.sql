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
-- Radio2026! y baja1 está desactivado. Los hashes son PBKDF2-HMAC-SHA256 con 600 000 iteraciones.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO usuario (id, rol, activo)
VALUES
    ('admin1', 'ADMINISTRADOR', TRUE),
    ('recepcion1', 'ADMINISTRATIVO', TRUE),
    ('medico1', 'MEDICO', TRUE),
    ('baja1', 'ADMINISTRATIVO', FALSE);

INSERT IGNORE INTO credencial (id_usuario, hash, sal)
VALUES
    ('admin1', 'JNz5Ncd3b7HDzECOVWqocO1ijJdizOPAPEF8pXK3LpY=', 'c2FsLWFkbWluMS1DVTIzIQ=='),
    ('recepcion1', 'iHNwA0+5larRA/A1fbWpr/LDVDXhPyE+uwmEi7PZiNs=', 'c2FsLXJlY2VwMS1DVTIzIQ=='),
    ('medico1', 'nvjiTAMSc5gPF2PwrQtIo8XDKpv1PP5BIpAMqMOQRKQ=', 'c2FsLW1lZGljbzEtQ1UyMw=='),
    ('baja1', 'sY2mWe0M99CBJT3b9OXXYBxG/TDymKOarEXS1coefOM=', 'c2FsLWJhamExLUNVMjMhIQ==');
