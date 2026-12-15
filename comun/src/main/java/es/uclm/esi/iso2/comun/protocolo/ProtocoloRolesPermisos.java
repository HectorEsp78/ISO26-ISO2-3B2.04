package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y serialización del protocolo TCP para CU18 «Gestionar roles y permisos» (DEC-039).
 */
public final class ProtocoloRolesPermisos {

    public static final String BUSCAR_USUARIOS = "BUSCAR_USUARIOS";
    public static final String REGISTRAR_USUARIO = "REGISTRAR_USUARIO";
    public static final String MODIFICAR_USUARIO = "MODIFICAR_USUARIO";
    public static final String CAMBIAR_ESTADO_USUARIO = "CAMBIAR_ESTADO_USUARIO";
    public static final String LISTAR_PERMISOS_CATALOGO = "LISTAR_PERMISOS_CATALOGO";
    public static final String OBTENER_PERMISOS_ROL = "OBTENER_PERMISOS_ROL";
    public static final String ACTUALIZAR_PERMISOS_ROL = "ACTUALIZAR_PERMISOS_ROL";
    public static final String COMPROBAR_PERMISO = "COMPROBAR_PERMISO";

    public static final int CAMPOS_USUARIO = 5;
    public static final int CAMPOS_PERMISO = 3;

    public static final String CAMPO_ID_USUARIO = "idUsuario";
    public static final String CAMPO_NOMBRE = "nombreCompleto";
    public static final String CAMPO_ROL = "rol";
    public static final String CAMPO_ACTIVO = "activo";
    public static final String CAMPO_PERMISO = "codigoPermiso";

    private ProtocoloRolesPermisos() {
    }

    // ---- Peticiones ----

    public static String peticionBuscarUsuarios(FiltroUsuariosDTO filtro) {
        FiltroUsuariosDTO f = filtro == null ? FiltroUsuariosDTO.SIN_FILTROS : filtro;
        return Protocolo.componer(
                BUSCAR_USUARIOS,
                texto(f.texto()),
                f.rol() == null ? "" : f.rol().name(),
                f.activo() == null ? "" : f.activo().toString());
    }

    public static String peticionRegistrarUsuario(AltaUsuarioRequestDTO req) {
        return Protocolo.componer(
                REGISTRAR_USUARIO,
                texto(req.idUsuario()),
                texto(req.nombreCompleto()),
                req.rol() == null ? "" : req.rol().name());
    }

    public static String peticionModificarUsuario(ModificarUsuarioRequestDTO req) {
        return Protocolo.componer(
                MODIFICAR_USUARIO,
                texto(req.idUsuario()),
                texto(req.nombreCompleto()),
                req.rol() == null ? "" : req.rol().name());
    }

    public static String peticionCambiarEstado(String idUsuario, boolean activo) {
        return Protocolo.componer(CAMBIAR_ESTADO_USUARIO, texto(idUsuario), String.valueOf(activo));
    }

    public static String peticionListarCatalogo() {
        return Protocolo.componer(LISTAR_PERMISOS_CATALOGO);
    }

    public static String peticionObtenerPermisosRol(Rol rol) {
        return Protocolo.componer(OBTENER_PERMISOS_ROL, rol == null ? "" : rol.name());
    }

    public static String peticionActualizarPermisosRol(ActualizarPermisosRolRequestDTO req) {
        List<String> campos = new ArrayList<>(3 + req.codigosPermiso().size());
        campos.add(ACTUALIZAR_PERMISOS_ROL);
        campos.add(req.rol() == null ? "" : req.rol().name());
        campos.add(String.valueOf(req.codigosPermiso().size()));
        campos.addAll(req.codigosPermiso());
        return Protocolo.componer(campos);
    }

    public static String peticionComprobarPermiso(String idUsuario, String codigoPermiso) {
        return Protocolo.componer(COMPROBAR_PERMISO, texto(idUsuario), texto(codigoPermiso));
    }

    // ---- Respuestas ----

    public static String respuestaUsuario(UsuarioSistema u) {
        List<String> campos = new ArrayList<>(1 + CAMPOS_USUARIO);
        campos.add(Protocolo.OK);
        campos.addAll(camposUsuario(u));
        return Protocolo.componer(campos);
    }

    public static String respuestaUsuarios(List<UsuarioSistema> usuarios) {
        List<String> campos = new ArrayList<>(2 + usuarios.size() * CAMPOS_USUARIO);
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(usuarios.size()));
        for (UsuarioSistema u : usuarios) {
            campos.addAll(camposUsuario(u));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaCatalogo(List<PermisoSistema> catalogo) {
        List<String> campos = new ArrayList<>(2 + catalogo.size() * CAMPOS_PERMISO);
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(catalogo.size()));
        for (PermisoSistema p : catalogo) {
            campos.addAll(camposPermiso(p));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaPermisosRol(PermisosRolDTO dto) {
        List<String> campos = new ArrayList<>(3 + dto.permisosConcedidos().size());
        campos.add(Protocolo.OK);
        campos.add(dto.rol().name());
        campos.add(String.valueOf(dto.permisosConcedidos().size()));
        campos.addAll(dto.permisosConcedidos());
        return Protocolo.componer(campos);
    }

    public static String respuestaAutorizado() {
        return Protocolo.componer(Protocolo.OK, "AUTORIZADO");
    }

    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    // ---- Deserialización ----

    public static UsuarioSistema usuarioUnicoDesdeCampos(List<String> datos) {
        if (datos.size() != CAMPOS_USUARIO) {
            throw new IllegalArgumentException("Número de campos de usuario no válido");
        }
        return usuarioDesdeCampos(datos, 0);
    }

    public static List<UsuarioSistema> usuariosDesdeCampos(List<String> datos) {
        int n = cantidad(datos, 0, CAMPOS_USUARIO);
        List<UsuarioSistema> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(usuarioDesdeCampos(datos, 1 + i * CAMPOS_USUARIO));
        }
        return lista;
    }

    public static List<PermisoSistema> catalogoDesdeCampos(List<String> datos) {
        int n = cantidad(datos, 0, CAMPOS_PERMISO);
        List<PermisoSistema> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int d = 1 + i * CAMPOS_PERMISO;
            lista.add(new PermisoSistema(datos.get(d), datos.get(d + 1), datos.get(d + 2)));
        }
        return lista;
    }

    public static PermisosRolDTO permisosRolDesdeCampos(List<String> datos) {
        if (datos.size() < 2) {
            throw new IllegalArgumentException("Faltan campos en los permisos del rol");
        }
        Rol rol = Rol.valueOf(datos.get(0));
        int n = cantidad(datos, 1, 1);
        List<String> permisos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            permisos.add(datos.get(2 + i));
        }
        return new PermisosRolDTO(rol, permisos);
    }

    // ---- Conversión interna ----

    public static List<String> camposUsuario(UsuarioSistema u) {
        return List.of(u.idUsuario(), texto(u.nombreCompleto()), u.rol().name(), String.valueOf(u.activo()),
                u.fechaAlta() == null ? "" : u.fechaAlta().toString());
    }

    public static List<String> camposPermiso(PermisoSistema p) {
        return List.of(p.codigo(), p.descripcion(), p.moduloCU());
    }

    private static UsuarioSistema usuarioDesdeCampos(List<String> c, int d) {
        try {
            String fecha = c.get(d + 4);
            return new UsuarioSistema(c.get(d), c.get(d + 1), Rol.valueOf(c.get(d + 2)), booleano(c.get(d + 3)),
                    fecha.isEmpty() ? null : LocalDateTime.parse(fecha));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Usuario no válido en la respuesta", e);
        }
    }

    private static boolean booleano(String valor) {
        if ("true".equals(valor)) {
            return true;
        }
        if ("false".equals(valor)) {
            return false;
        }
        throw new IllegalArgumentException("Booleano no válido: " + valor);
    }

    private static int cantidad(List<String> datos, int pos, int camposPorElemento) {
        if (pos >= datos.size()) {
            throw new IllegalArgumentException("Falta el número de elementos");
        }
        int n;
        try {
            n = Integer.parseInt(datos.get(pos));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de elementos no válido", e);
        }
        if (n < 0 || datos.size() != pos + 1 + n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no coincide con el de elementos");
        }
        return n;
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
