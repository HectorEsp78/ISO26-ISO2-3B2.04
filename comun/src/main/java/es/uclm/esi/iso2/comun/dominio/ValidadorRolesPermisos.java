package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validaciones de CU18 compartidas entre cliente y servidor (RN-03 a RN-08).
 * Alineado con la tabla {@code usuario} de CU23 ({@code id VARCHAR(20)}, {@link Rol}).
 */
public final class ValidadorRolesPermisos {

    public static final int MIN_ID_USUARIO = 3;
    public static final int MAX_ID_USUARIO = 20;
    public static final int MIN_NOMBRE = 2;
    public static final int MAX_NOMBRE = 120;
    public static final String PERMISO_PROTEGIDO_ADMIN = "GESTIONAR_ROLES_PERMISOS";

    private static final Pattern PATRON_ID = Pattern.compile("^[A-Za-z0-9._-]+$");

    public Optional<ErrorCampo> validarIdUsuario(String idUsuario) {
        String limpio = idUsuario == null ? "" : idUsuario.strip();
        if (limpio.isEmpty()) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (limpio.length() < MIN_ID_USUARIO || limpio.length() > MAX_ID_USUARIO
                || !PATRON_ID.matcher(limpio).matches()) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    public Optional<ErrorCampo> validarNombreCompleto(String nombreCompleto) {
        String limpio = nombreCompleto == null ? "" : nombreCompleto.strip();
        if (limpio.isEmpty()) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_NOMBRE, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (limpio.length() < MIN_NOMBRE || limpio.length() > MAX_NOMBRE) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_NOMBRE, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    public Optional<ErrorCampo> validarAlta(AltaUsuarioRequestDTO req) {
        if (req == null) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO));
        }
        Optional<ErrorCampo> errId = validarIdUsuario(req.idUsuario());
        if (errId.isPresent()) {
            return errId;
        }
        Optional<ErrorCampo> errNombre = validarNombreCompleto(req.nombreCompleto());
        if (errNombre.isPresent()) {
            return errNombre;
        }
        if (req.rol() == null) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ROL, CodigoError.CAMPO_OBLIGATORIO));
        }
        return Optional.empty();
    }

    public Optional<ErrorCampo> validarModificacion(ModificarUsuarioRequestDTO req) {
        if (req == null) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO));
        }
        Optional<ErrorCampo> errId = validarIdUsuario(req.idUsuario());
        if (errId.isPresent()) {
            return errId;
        }
        Optional<ErrorCampo> errNombre = validarNombreCompleto(req.nombreCompleto());
        if (errNombre.isPresent()) {
            return errNombre;
        }
        if (req.rol() == null) {
            return Optional.of(new ErrorCampo(ProtocoloRolesPermisos.CAMPO_ROL, CodigoError.CAMPO_OBLIGATORIO));
        }
        return Optional.empty();
    }
}
