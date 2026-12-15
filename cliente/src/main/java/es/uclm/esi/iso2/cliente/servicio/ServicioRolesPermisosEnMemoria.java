package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Implementación en memoria de {@link IServicioRolesPermisos} para el modo sin servidor ({@code memoria}).
 */
public class ServicioRolesPermisosEnMemoria implements IServicioRolesPermisos {

    private final Map<String, UsuarioSistema> usuarios = new LinkedHashMap<>();
    private final Map<String, PermisoSistema> catalogo = new LinkedHashMap<>();
    private final Map<Rol, Set<String>> permisosPorRol = new EnumMap<>(Rol.class);

    public ServicioRolesPermisosEnMemoria() {
        for (Rol rol : Rol.values()) {
            permisosPorRol.put(rol, new LinkedHashSet<>());
        }
    }

    public static ServicioRolesPermisosEnMemoria conDatosDeEjemplo() {
        ServicioRolesPermisosEnMemoria servicio = new ServicioRolesPermisosEnMemoria();
        servicio.usuarios.put("admin1", new UsuarioSistema("admin1", Rol.ADMINISTRADOR, true));
        servicio.usuarios.put("recepcion1", new UsuarioSistema("recepcion1", Rol.ADMINISTRATIVO, true));
        servicio.usuarios.put("medico1", new UsuarioSistema("medico1", Rol.MEDICO, true));
        servicio.usuarios.put("baja1", new UsuarioSistema("baja1", Rol.ADMINISTRATIVO, false));

        for (PermisoSistema p : catalogoEjemplo()) {
            servicio.catalogo.put(p.codigo(), p);
        }
        servicio.permisosPorRol.get(Rol.PACIENTE).addAll(List.of(
                "CONSULTAR_MIS_CITAS", "GESTIONAR_NOTIFICACIONES", "CONSULTAR_HISTORIAL",
                "REGISTRAR_INCIDENCIAS", "CONSULTAR_MIS_SEGUIMIENTOS"));
        servicio.permisosPorRol.get(Rol.MEDICO).addAll(List.of(
                "SOLICITAR_PRUEBAS", "PRESCRIBIR_SEGUIMIENTOS", "GESTIONAR_SOLICITUDES",
                "GESTIONAR_INFORMES", "REGISTRAR_PRUEBAS", "CONSULTAR_ESTADISTICAS",
                "CONSULTAR_DISPONIBILIDAD"));
        servicio.permisosPorRol.get(Rol.ADMINISTRATIVO).addAll(List.of(
                "GESTIONAR_PACIENTES", "GESTIONAR_CITAS", "ADMINISTRAR_AGENDAS",
                "GESTIONAR_LISTAS_ESPERA", "CONSULTAR_INFORMES_OPERATIVOS", "GESTIONAR_OPERACIONES_GUARDADAS"));
        servicio.permisosPorRol.get(Rol.ADMINISTRADOR).addAll(List.of(
                "CONFIGURAR_PARAMETROS", ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN,
                "INTEGRAR_SISTEMAS", "CONSULTAR_ESTADISTICAS_GLOBALES", "GESTIONAR_COPIAS_SEGURIDAD"));
        return servicio;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        FiltroUsuariosDTO f = filtro == null ? FiltroUsuariosDTO.SIN_FILTROS : filtro;
        String texto = f.texto() == null ? "" : f.texto().strip().toLowerCase(Locale.ROOT);
        List<UsuarioSistema> resultado = new ArrayList<>();
        for (UsuarioSistema u : usuarios.values()) {
            if (!texto.isEmpty() && !u.idUsuario().toLowerCase(Locale.ROOT).contains(texto)) {
                continue;
            }
            if (f.rol() != null && u.rol() != f.rol()) {
                continue;
            }
            if (f.activo() != null && u.activo() != f.activo()) {
                continue;
            }
            resultado.add(u);
        }
        resultado.sort(Comparator.comparing(UsuarioSistema::idUsuario));
        return resultado;
    }

    @Override
    public UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req) {
        String id = req.idUsuario().strip();
        if (usuarios.containsKey(id)) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.USUARIO_DUPLICADO, id);
        }
        UsuarioSistema creado = new UsuarioSistema(id, req.rol(), true);
        usuarios.put(id, creado);
        return creado;
    }

    @Override
    public UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req) {
        String id = req.idUsuario().strip();
        UsuarioSistema actual = obtenerUsuario(id);
        if (actual.rol() == Rol.ADMINISTRADOR && actual.activo() && req.rol() != Rol.ADMINISTRADOR
                && contarAdministradoresActivos() <= 1) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.ULTIMO_ADMINISTRADOR, id);
        }
        UsuarioSistema actualizado = new UsuarioSistema(id, req.rol(), actual.activo());
        usuarios.put(id, actualizado);
        return actualizado;
    }

    @Override
    public UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo) {
        String id = idUsuario.strip();
        UsuarioSistema actual = obtenerUsuario(id);
        if (actual.rol() == Rol.ADMINISTRADOR && actual.activo() && !activo
                && contarAdministradoresActivos() <= 1) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.ULTIMO_ADMINISTRADOR, id);
        }
        UsuarioSistema actualizado = new UsuarioSistema(id, actual.rol(), activo);
        usuarios.put(id, actualizado);
        return actualizado;
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        return List.copyOf(catalogo.values());
    }

    @Override
    public PermisosRolDTO obtenerPermisosRol(Rol rol) {
        List<String> permisos = new ArrayList<>(permisosPorRol.get(rol));
        permisos.sort(String::compareTo);
        return new PermisosRolDTO(rol, permisos);
    }

    @Override
    public PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req) {
        Set<String> nuevos = new LinkedHashSet<>();
        for (String codigo : req.codigosPermiso()) {
            String limpio = codigo.strip();
            if (!catalogo.containsKey(limpio)) {
                throw new ExcepcionServicioRolesPermisos(CodigoError.PERMISO_NO_ENCONTRADO, limpio);
            }
            nuevos.add(limpio);
        }
        if (req.rol() == Rol.ADMINISTRADOR && !nuevos.contains(ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN)) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.PERMISO_PROTEGIDO,
                    ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN);
        }
        permisosPorRol.put(req.rol(), nuevos);
        return obtenerPermisosRol(req.rol());
    }

    @Override
    public boolean comprobarPermiso(String idUsuario, String codigoPermiso) {
        UsuarioSistema usuario = usuarios.get(idUsuario == null ? "" : idUsuario.strip());
        return usuario != null && usuario.activo()
                && permisosPorRol.get(usuario.rol()).contains(codigoPermiso);
    }

    private UsuarioSistema obtenerUsuario(String id) {
        UsuarioSistema usuario = usuarios.get(id);
        if (usuario == null) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.USUARIO_NO_ENCONTRADO, id);
        }
        return usuario;
    }

    private long contarAdministradoresActivos() {
        return usuarios.values().stream()
                .filter(u -> u.rol() == Rol.ADMINISTRADOR && u.activo())
                .count();
    }

    private static List<PermisoSistema> catalogoEjemplo() {
        return List.of(
                new PermisoSistema("CONSULTAR_MIS_CITAS", "Consultar y gestionar las citas del paciente", "CU01"),
                new PermisoSistema("GESTIONAR_NOTIFICACIONES", "Consultar y configurar notificaciones", "CU02"),
                new PermisoSistema("CONSULTAR_HISTORIAL", "Consultar el historial de pruebas del paciente", "CU03"),
                new PermisoSistema("REGISTRAR_INCIDENCIAS", "Registrar incidencias y encuestas", "CU04"),
                new PermisoSistema("CONSULTAR_MIS_SEGUIMIENTOS", "Consultar seguimientos del paciente", "CU05"),
                new PermisoSistema("SOLICITAR_PRUEBAS", "Solicitar pruebas diagnósticas", "CU06"),
                new PermisoSistema("PRESCRIBIR_SEGUIMIENTOS", "Prescribir pruebas de seguimiento", "CU07"),
                new PermisoSistema("GESTIONAR_SOLICITUDES", "Consultar y cancelar solicitudes", "CU08"),
                new PermisoSistema("GESTIONAR_INFORMES", "Redactar y consultar informes", "CU09"),
                new PermisoSistema("REGISTRAR_PRUEBAS", "Registrar la realización de pruebas", "CU10"),
                new PermisoSistema("CONSULTAR_ESTADISTICAS", "Consultar estadísticas del médico", "CU11"),
                new PermisoSistema("GESTIONAR_PACIENTES", "Alta, modificación y baja de pacientes", "CU12"),
                new PermisoSistema("GESTIONAR_CITAS", "Programar, reprogramar y cancelar citas", "CU13"),
                new PermisoSistema("ADMINISTRAR_AGENDAS", "Administrar agendas de recursos", "CU14"),
                new PermisoSistema("CONSULTAR_DISPONIBILIDAD", "Consultar disponibilidad de recursos", "CU14"),
                new PermisoSistema("GESTIONAR_LISTAS_ESPERA", "Gestionar listas de espera", "CU15"),
                new PermisoSistema("CONSULTAR_INFORMES_OPERATIVOS", "Generar informes operativos", "CU16"),
                new PermisoSistema("CONFIGURAR_PARAMETROS", "Configurar tipos de prueba y horario", "CU17"),
                new PermisoSistema(ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN,
                        "Gestionar usuarios, roles y permisos del sistema", "CU18"),
                new PermisoSistema("INTEGRAR_SISTEMAS", "Gestionar sistemas hospitalarios externos", "CU20"),
                new PermisoSistema("CONSULTAR_ESTADISTICAS_GLOBALES", "Generar estadísticas globales", "CU21"),
                new PermisoSistema("GESTIONAR_OPERACIONES_GUARDADAS", "Guardar y retomar operaciones", "CU22"),
                new PermisoSistema("GESTIONAR_COPIAS_SEGURIDAD", "Crear y listar copias de seguridad", "CU24"));
    }
}
