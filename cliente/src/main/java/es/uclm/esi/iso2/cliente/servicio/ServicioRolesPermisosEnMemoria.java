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

import java.time.LocalDateTime;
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
        LocalDateTime alta = LocalDateTime.of(2026, 12, 1, 9, 0);
        servicio.usuarios.put("admin1",
                new UsuarioSistema("admin1", "Administrador del sistema", Rol.ADMINISTRADOR, true, alta));
        servicio.usuarios.put("recepcion1",
                new UsuarioSistema("recepcion1", "Personal de recepción", Rol.ADMINISTRATIVO, true, alta));
        servicio.usuarios.put("medico1", new UsuarioSistema("medico1", "Médico de ejemplo", Rol.MEDICO, true, alta));
        servicio.usuarios.put("baja1",
                new UsuarioSistema("baja1", "Usuario dado de baja", Rol.ADMINISTRATIVO, false, alta));
        servicio.usuarios.put("12345678Z",
                new UsuarioSistema("12345678Z", "Lucía García Martín", Rol.PACIENTE, true, alta));

        for (PermisoSistema p : catalogoEjemplo()) {
            servicio.catalogo.put(p.codigo(), p);
        }
        servicio.permisosPorRol.get(Rol.PACIENTE).addAll(List.of(
                "GESTIONAR_MIS_CITAS", "CONSULTAR_NOTIFICACIONES", "CONSULTAR_HISTORIAL", "REGISTRAR_OPINION",
                "CONSULTAR_MIS_SEGUIMIENTOS"));
        servicio.permisosPorRol.get(Rol.MEDICO).addAll(List.of(
                "SOLICITAR_PRUEBAS", "PRESCRIBIR_SEGUIMIENTOS", "GESTIONAR_SOLICITUDES", "GESTIONAR_INFORMES",
                "REGISTRAR_PRUEBAS", "CONSULTAR_ESTADISTICAS", "ADMINISTRAR_AGENDAS"));
        servicio.permisosPorRol.get(Rol.ADMINISTRATIVO).addAll(List.of(
                "GESTIONAR_PACIENTES", "GESTIONAR_CITAS", "ADMINISTRAR_AGENDAS", "ADMINISTRAR_LISTAS_ESPERA",
                "GENERAR_INFORMES_OPERATIVOS", "GUARDAR_OPERACIONES_EN_CURSO"));
        servicio.permisosPorRol.get(Rol.ADMINISTRADOR).addAll(List.of(
                "CONFIGURAR_PARAMETROS", ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN, "AUDITAR_ACTIVIDADES",
                "INTEGRAR_SISTEMAS", "GENERAR_ESTADISTICAS_GLOBALES", "CREAR_COPIA_SEGURIDAD"));
        return servicio;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        FiltroUsuariosDTO f = filtro == null ? FiltroUsuariosDTO.SIN_FILTROS : filtro;
        String texto = f.texto() == null ? "" : f.texto().strip().toLowerCase(Locale.ROOT);
        List<UsuarioSistema> resultado = new ArrayList<>();
        for (UsuarioSistema u : usuarios.values()) {
            if (!texto.isEmpty() && !u.idUsuario().toLowerCase(Locale.ROOT).contains(texto)
                    && !u.nombreCompleto().toLowerCase(Locale.ROOT).contains(texto)) {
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
        if (buscar(id) != null) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.USUARIO_DUPLICADO, id);
        }
        UsuarioSistema creado = new UsuarioSistema(id, req.nombreCompleto().strip(), req.rol(), true,
                LocalDateTime.now().withNano(0));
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
        UsuarioSistema actualizado = new UsuarioSistema(actual.idUsuario(), req.nombreCompleto().strip(), req.rol(),
                actual.activo(), actual.fechaAlta());
        usuarios.put(actual.idUsuario(), actualizado);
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
        UsuarioSistema actualizado = new UsuarioSistema(actual.idUsuario(), actual.nombreCompleto(), actual.rol(),
                activo, actual.fechaAlta());
        usuarios.put(actual.idUsuario(), actualizado);
        return actualizado;
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        // Mismo orden que el servidor: por módulo y, dentro de cada módulo, por código.
        return catalogo.values().stream()
                .sorted(Comparator.comparing(PermisoSistema::moduloCU).thenComparing(PermisoSistema::codigo))
                .toList();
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
        UsuarioSistema usuario = buscar(idUsuario == null ? "" : idUsuario.strip());
        return usuario != null && usuario.activo()
                && permisosPorRol.get(usuario.rol()).contains(codigoPermiso);
    }

    /** Busca por identificador sin distinguir mayúsculas, como el servidor (RN-04). */
    private UsuarioSistema buscar(String id) {
        return usuarios.values().stream()
                .filter(u -> u.idUsuario().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    private UsuarioSistema obtenerUsuario(String id) {
        UsuarioSistema usuario = buscar(id);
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

    /** Catálogo de {@code 02_datos.sql}, con las mismas descripciones y módulos que el servidor. */
    private static List<PermisoSistema> catalogoEjemplo() {
        return List.of(
                new PermisoSistema("GESTIONAR_MIS_CITAS",
                        "Consultar, confirmar, reprogramar o cancelar citas propias", "CU01"),
                new PermisoSistema("CONSULTAR_NOTIFICACIONES",
                        "Consultar y abrir notificaciones propias", "CU02"),
                new PermisoSistema("CONSULTAR_HISTORIAL",
                        "Consultar el historial de pruebas diagnósticas realizadas", "CU03"),
                new PermisoSistema("REGISTRAR_OPINION",
                        "Registrar incidencias y encuestas de satisfacción", "CU04"),
                new PermisoSistema("CONSULTAR_MIS_SEGUIMIENTOS",
                        "Consultar pruebas de seguimiento propias", "CU05"),
                new PermisoSistema("SOLICITAR_PRUEBAS",
                        "Solicitar pruebas diagnósticas para pacientes activos", "CU06"),
                new PermisoSistema("PRESCRIBIR_SEGUIMIENTOS",
                        "Prescribir, consultar y finalizar pruebas de seguimiento", "CU07"),
                new PermisoSistema("GESTIONAR_SOLICITUDES",
                        "Consultar y gestionar el estado de solicitudes propias", "CU08"),
                new PermisoSistema("GESTIONAR_INFORMES",
                        "Crear, editar, finalizar y consultar informes e imágenes", "CU09"),
                new PermisoSistema("REGISTRAR_PRUEBAS",
                        "Registrar realización de pruebas e incidencias", "CU10"),
                new PermisoSistema("CONSULTAR_ESTADISTICAS",
                        "Consultar estadísticas de solicitudes y seguimiento", "CU11"),
                new PermisoSistema("GESTIONAR_PACIENTES",
                        "Dar de alta, modificar, buscar y dar de baja pacientes", "CU12"),
                new PermisoSistema("GESTIONAR_CITAS",
                        "Asignar, reprogramar y cancelar citas médicas", "CU13"),
                new PermisoSistema("ADMINISTRAR_AGENDAS",
                        "Consultar y administrar agendas y disponibilidad", "CU14"),
                new PermisoSistema("ADMINISTRAR_LISTAS_ESPERA",
                        "Gestionar listas de espera, prioridades y huecos", "CU15"),
                new PermisoSistema("GENERAR_INFORMES_OPERATIVOS",
                        "Generar informes operativos de ocupación, esperas y cancelaciones", "CU16"),
                new PermisoSistema("GUARDAR_OPERACIONES_EN_CURSO",
                        "Guardar, recuperar y confirmar operaciones en curso", "CU22"),
                new PermisoSistema("CONFIGURAR_PARAMETROS",
                        "Configurar tipos de prueba y horario general del centro", "CU17"),
                new PermisoSistema(ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN,
                        "Gestionar usuarios, roles y matriz de permisos (protegido)", "CU18"),
                new PermisoSistema("AUDITAR_ACTIVIDADES",
                        "Consultar el registro de auditoría de actividades", "CU19"),
                new PermisoSistema("INTEGRAR_SISTEMAS",
                        "Gestionar integraciones con sistemas hospitalarios externos", "CU20"),
                new PermisoSistema("GENERAR_ESTADISTICAS_GLOBALES",
                        "Generar estadísticas globales del sistema", "CU21"),
                new PermisoSistema("CREAR_COPIA_SEGURIDAD",
                        "Crear y listar copias de seguridad de la base de datos", "CU24"));
    }
}
