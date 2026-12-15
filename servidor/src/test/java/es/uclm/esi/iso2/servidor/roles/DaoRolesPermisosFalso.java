package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * DAO de roles y permisos en memoria para las pruebas cruzadas de CU18. Busca los identificadores sin distinguir
 * mayúsculas, como el DAO real, y cuenta cuántas veces se ha modificado la matriz de permisos.
 */
public final class DaoRolesPermisosFalso implements IRolesPermisosDAO {

    static final LocalDateTime FECHA_ALTA = LocalDateTime.of(2026, 12, 1, 9, 0);

    private final Map<String, UsuarioSistema> usuarios = new LinkedHashMap<>();
    private final List<PermisoSistema> catalogo = new ArrayList<>();
    private final Map<Rol, Set<String>> matriz = new EnumMap<>(Rol.class);
    private int reemplazos;

    public DaoRolesPermisosFalso usuario(String id, Rol rol, boolean activo) {
        usuarios.put(id.toLowerCase(Locale.ROOT), new UsuarioSistema(id, "Nombre de " + id, rol, activo, FECHA_ALTA));
        return this;
    }

    public DaoRolesPermisosFalso permiso(String codigo) {
        catalogo.add(new PermisoSistema(codigo, "Descripción de " + codigo, "CU00"));
        return this;
    }

    public DaoRolesPermisosFalso concede(Rol rol, String... codigos) {
        matriz.computeIfAbsent(rol, r -> new TreeSet<>()).addAll(List.of(codigos));
        return this;
    }

    public int reemplazos() {
        return reemplazos;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        FiltroUsuariosDTO f = filtro == null ? FiltroUsuariosDTO.SIN_FILTROS : filtro;
        return usuarios.values().stream()
                .filter(u -> f.texto() == null || f.texto().isBlank()
                        || u.idUsuario().toLowerCase(Locale.ROOT).contains(f.texto().strip().toLowerCase(Locale.ROOT))
                        || u.nombreCompleto().toLowerCase(Locale.ROOT).contains(f.texto().strip().toLowerCase(Locale.ROOT)))
                .filter(u -> f.rol() == null || u.rol() == f.rol())
                .filter(u -> f.activo() == null || u.activo() == f.activo())
                .sorted(Comparator.comparing(UsuarioSistema::idUsuario))
                .toList();
    }

    @Override
    public Optional<UsuarioSistema> buscarUsuarioPorId(String idUsuario) {
        return Optional.ofNullable(usuarios.get(idUsuario.toLowerCase(Locale.ROOT)));
    }

    @Override
    public int contarAdministradoresActivos() {
        return (int) usuarios.values().stream()
                .filter(u -> u.rol() == Rol.ADMINISTRADOR && u.activo()).count();
    }

    @Override
    public UsuarioSistema crearUsuario(UsuarioSistema usuario) {
        usuarios.put(usuario.idUsuario().toLowerCase(Locale.ROOT), usuario);
        return usuario;
    }

    @Override
    public boolean actualizarUsuario(String idUsuario, String nombreCompleto, Rol nuevoRol) {
        UsuarioSistema actual = usuarios.get(idUsuario.toLowerCase(Locale.ROOT));
        if (actual == null) {
            return false;
        }
        usuarios.put(idUsuario.toLowerCase(Locale.ROOT), new UsuarioSistema(actual.idUsuario(), nombreCompleto, nuevoRol, actual.activo(),
                actual.fechaAlta()));
        return true;
    }

    @Override
    public boolean actualizarEstadoUsuario(String idUsuario, boolean activo) {
        UsuarioSistema actual = usuarios.get(idUsuario.toLowerCase(Locale.ROOT));
        if (actual == null) {
            return false;
        }
        usuarios.put(idUsuario.toLowerCase(Locale.ROOT), new UsuarioSistema(actual.idUsuario(), actual.nombreCompleto(), actual.rol(), activo,
                actual.fechaAlta()));
        return true;
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        return List.copyOf(catalogo);
    }

    @Override
    public List<String> listarCodigosPermisosRol(Rol rol) {
        return List.copyOf(matriz.getOrDefault(rol, Set.of()));
    }

    @Override
    public void reemplazarPermisosRol(Rol rol, List<String> codigosPermiso) {
        reemplazos++;
        matriz.put(rol, new TreeSet<>(codigosPermiso));
    }

    @Override
    public boolean rolTienePermiso(Rol rol, String codigoPermiso) {
        return matriz.getOrDefault(rol, Set.of()).contains(codigoPermiso);
    }
}
