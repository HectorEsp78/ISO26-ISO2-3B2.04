package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lógica de negocio y autorización RBAC de CU18 «Gestionar roles y permisos» (RN-01 a RN-11).
 */
public class RolesPermisosService implements IRolesPermisosService {

    private final IRolesPermisosDAO dao;
    private final ValidadorRolesPermisos validador;
    private final Clock reloj;

    public RolesPermisosService(IRolesPermisosDAO dao) {
        this(dao, new ValidadorRolesPermisos(), Clock.systemDefaultZone());
    }

    public RolesPermisosService(IRolesPermisosDAO dao, ValidadorRolesPermisos validador) {
        this(dao, validador, Clock.systemDefaultZone());
    }

    /** El reloj fija la fecha de alta que asigna el servidor (RN-03); en las pruebas es fijo. */
    public RolesPermisosService(IRolesPermisosDAO dao, ValidadorRolesPermisos validador, Clock reloj) {
        this.dao = dao;
        this.validador = validador;
        this.reloj = reloj;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        return dao.buscarUsuarios(filtro);
    }

    @Override
    public synchronized UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req) {
        Optional<ErrorCampo> err = validador.validarAlta(req);
        if (err.isPresent()) {
            throw new RolesPermisosException(err.get().codigo(), err.get().campo());
        }
        String id = req.idUsuario().strip();
        if (dao.buscarUsuarioPorId(id).isPresent()) {
            throw new RolesPermisosException(CodigoError.USUARIO_DUPLICADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO);
        }
        LocalDateTime alta = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        return dao.crearUsuario(new UsuarioSistema(id, req.nombreCompleto().strip(), req.rol(), true, alta));
    }

    @Override
    public synchronized UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req) {
        Optional<ErrorCampo> err = validador.validarModificacion(req);
        if (err.isPresent()) {
            throw new RolesPermisosException(err.get().codigo(), err.get().campo());
        }
        String id = req.idUsuario().strip();
        UsuarioSistema actual = dao.buscarUsuarioPorId(id).orElseThrow(
                () -> new RolesPermisosException(CodigoError.USUARIO_NO_ENCONTRADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO));

        if (actual.activo() && actual.rol() == Rol.ADMINISTRADOR && req.rol() != Rol.ADMINISTRADOR
                && dao.contarAdministradoresActivos() <= 1) {
            throw new RolesPermisosException(CodigoError.ULTIMO_ADMINISTRADOR, ProtocoloRolesPermisos.CAMPO_ROL);
        }

        String nombre = req.nombreCompleto().strip();
        dao.actualizarUsuario(actual.idUsuario(), nombre, req.rol());
        return new UsuarioSistema(actual.idUsuario(), nombre, req.rol(), actual.activo(), actual.fechaAlta());
    }

    @Override
    public synchronized UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo) {
        Optional<ErrorCampo> errId = validador.validarIdUsuario(idUsuario);
        if (errId.isPresent()) {
            throw new RolesPermisosException(errId.get().codigo(), errId.get().campo());
        }
        String id = idUsuario.strip();
        UsuarioSistema actual = dao.buscarUsuarioPorId(id).orElseThrow(
                () -> new RolesPermisosException(CodigoError.USUARIO_NO_ENCONTRADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO));

        if (!activo && actual.activo() && actual.rol() == Rol.ADMINISTRADOR
                && dao.contarAdministradoresActivos() <= 1) {
            throw new RolesPermisosException(CodigoError.ULTIMO_ADMINISTRADOR, ProtocoloRolesPermisos.CAMPO_ACTIVO);
        }

        dao.actualizarEstadoUsuario(actual.idUsuario(), activo);
        return new UsuarioSistema(actual.idUsuario(), actual.nombreCompleto(), actual.rol(), activo,
                actual.fechaAlta());
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        return dao.listarCatalogoPermisos();
    }

    @Override
    public PermisosRolDTO obtenerPermisosRol(Rol rol) {
        if (rol == null) {
            throw new RolesPermisosException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL);
        }
        return new PermisosRolDTO(rol, dao.listarCodigosPermisosRol(rol));
    }

    @Override
    public synchronized PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req) {
        if (req == null || req.rol() == null) {
            throw new RolesPermisosException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL);
        }
        Set<String> catalogo = dao.listarCatalogoPermisos().stream()
                .map(PermisoSistema::codigo)
                .collect(Collectors.toSet());

        Set<String> normalizados = new LinkedHashSet<>();
        for (String codigo : req.codigosPermiso()) {
            String limpio = codigo == null ? "" : codigo.strip();
            if (!catalogo.contains(limpio)) {
                throw new RolesPermisosException(CodigoError.PERMISO_NO_ENCONTRADO, limpio);
            }
            normalizados.add(limpio);
        }

        if (req.rol() == Rol.ADMINISTRADOR && !normalizados.contains(ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN)) {
            throw new RolesPermisosException(CodigoError.PERMISO_PROTEGIDO, ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN);
        }

        List<String> ordenados = normalizados.stream().sorted().toList();
        dao.reemplazarPermisosRol(req.rol(), ordenados);
        return new PermisosRolDTO(req.rol(), ordenados);
    }

    @Override
    public void comprobarPermiso(String idUsuario, String codigoPermiso) {
        if (codigoPermiso == null || codigoPermiso.isBlank()) {
            throw new RolesPermisosException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_PERMISO);
        }
        String permiso = codigoPermiso.strip();
        if (!tienePermiso(idUsuario, permiso)) {
            throw new RolesPermisosException(CodigoError.ACCESO_DENEGADO, permiso);
        }
    }

    @Override
    public boolean tienePermiso(String idUsuario, String codigoPermiso) {
        if (idUsuario == null || idUsuario.isBlank() || codigoPermiso == null || codigoPermiso.isBlank()) {
            return false;
        }
        Optional<UsuarioSistema> usuarioOpt = dao.buscarUsuarioPorId(idUsuario.strip());
        if (usuarioOpt.isEmpty() || !usuarioOpt.get().activo()) {
            return false;
        }
        return dao.rolTienePermiso(usuarioOpt.get().rol(), codigoPermiso.strip());
    }

    @Override
    public void comprobarOperacion(Sesion sesion, String operacion) {
        if (sesion == null) {
            throw new RolesPermisosException(CodigoError.ACCESO_DENEGADO, operacion);
        }
        Optional<String> permisoRequerido = MapaPermisosOperaciones.permisoRequerido(operacion);
        if (permisoRequerido.isEmpty()) {
            return;
        }
        // Sin catálogo cargado ningún rol tiene permisos: se rechaza (RN-10), no se deja pasar.
        comprobarPermiso(sesion.idUsuario(), permisoRequerido.get());
    }
}
