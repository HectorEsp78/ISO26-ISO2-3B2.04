package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.servidor.roles.IRolesPermisosService;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosException;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo TCP para CU18 «Gestionar roles y permisos» (DEC-039).
 */
public final class OperacionesRolesPermisos {

    private static final int ARGS_BUSCAR = 3;
    private static final int ARGS_USUARIO = 3;
    private static final int ARGS_ESTADO = 2;
    private static final int ARGS_CATALOGO = 0;
    private static final int ARGS_OBTENER_ROL = 1;
    private static final int ARGS_COMPROBAR = 2;

    private OperacionesRolesPermisos() {
    }

    public static void registrar(ManejadorPeticiones manejador, IRolesPermisosService servicio) {
        manejador.registrar(ProtocoloRolesPermisos.BUSCAR_USUARIOS, a -> responder(a, ARGS_BUSCAR, () -> {
            FiltroUsuariosDTO filtro = new FiltroUsuariosDTO(
                    a.get(0).isBlank() ? null : a.get(0),
                    rolOpcional(a.get(1)),
                    booleanoOpcional(a.get(2), ProtocoloRolesPermisos.CAMPO_ACTIVO));
            return ProtocoloRolesPermisos.respuestaUsuarios(servicio.buscarUsuarios(filtro));
        }));

        manejador.registrar(ProtocoloRolesPermisos.REGISTRAR_USUARIO, a -> responder(a, ARGS_USUARIO, () -> {
            AltaUsuarioRequestDTO req = new AltaUsuarioRequestDTO(a.get(0), a.get(1), rolOpcional(a.get(2)));
            return ProtocoloRolesPermisos.respuestaUsuario(servicio.registrarUsuario(req));
        }));

        manejador.registrar(ProtocoloRolesPermisos.MODIFICAR_USUARIO, a -> responder(a, ARGS_USUARIO, () -> {
            ModificarUsuarioRequestDTO req = new ModificarUsuarioRequestDTO(a.get(0), a.get(1), rolOpcional(a.get(2)));
            return ProtocoloRolesPermisos.respuestaUsuario(servicio.modificarUsuario(req));
        }));

        manejador.registrar(ProtocoloRolesPermisos.CAMBIAR_ESTADO_USUARIO, a -> responder(a, ARGS_ESTADO, () -> {
            boolean activo = booleanoObligatorio(a.get(1), ProtocoloRolesPermisos.CAMPO_ACTIVO);
            return ProtocoloRolesPermisos.respuestaUsuario(servicio.cambiarEstadoUsuario(a.get(0), activo));
        }));

        manejador.registrar(ProtocoloRolesPermisos.LISTAR_PERMISOS_CATALOGO, a -> responder(a, ARGS_CATALOGO,
                () -> ProtocoloRolesPermisos.respuestaCatalogo(servicio.listarCatalogoPermisos())));

        manejador.registrar(ProtocoloRolesPermisos.OBTENER_PERMISOS_ROL, a -> responder(a, ARGS_OBTENER_ROL, () -> {
            Rol rol = rolObligatorio(a.get(0));
            return ProtocoloRolesPermisos.respuestaPermisosRol(servicio.obtenerPermisosRol(rol));
        }));

        manejador.registrar(ProtocoloRolesPermisos.ACTUALIZAR_PERMISOS_ROL, a -> {
            if (a.size() < 2) {
                throw new IllegalArgumentException("Faltan argumentos para actualizar permisos del rol");
            }
            try {
                Rol rol = rolObligatorio(a.get(0));
                int n;
                try {
                    n = Integer.parseInt(a.get(1).strip());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Número de permisos no válido", e);
                }
                if (n < 0 || a.size() != 2 + n) {
                    throw new IllegalArgumentException("El número de permisos no coincide con los argumentos");
                }
                List<String> permisos = new ArrayList<>(a.subList(2, a.size()));
                return ProtocoloRolesPermisos.respuestaPermisosRol(
                        servicio.actualizarPermisosRol(new ActualizarPermisosRolRequestDTO(rol, permisos)));
            } catch (RolesPermisosException e) {
                return ProtocoloRolesPermisos.respuestaError(e.codigo(), e.detalle());
            }
        });

        manejador.registrar(ProtocoloRolesPermisos.COMPROBAR_PERMISO, a -> responder(a, ARGS_COMPROBAR, () -> {
            servicio.comprobarPermiso(a.get(0), a.get(1));
            return ProtocoloRolesPermisos.respuestaAutorizado();
        }));
    }

    private static String responder(List<String> args, int esperados, Supplier<String> operacion) {
        if (args.size() != esperados) {
            throw new IllegalArgumentException("Se esperaban " + esperados + " argumentos y hay " + args.size());
        }
        try {
            return operacion.get();
        } catch (RolesPermisosException e) {
            return ProtocoloRolesPermisos.respuestaError(e.codigo(), e.detalle());
        }
    }

    private static Rol rolOpcional(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Rol.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new RolesPermisosException(CodigoError.ROL_NO_ENCONTRADO, limpio);
        }
    }

    private static Rol rolObligatorio(String texto) {
        Rol rol = rolOpcional(texto);
        if (rol == null) {
            throw new RolesPermisosException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL);
        }
        return rol;
    }

    private static Boolean booleanoOpcional(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        return booleanoObligatorio(limpio, campo);
    }

    private static boolean booleanoObligatorio(String texto, String campo) {
        String limpio = texto.strip();
        if ("true".equals(limpio)) {
            return true;
        }
        if ("false".equals(limpio)) {
            return false;
        }
        throw new RolesPermisosException(CodigoError.CAMPO_NO_VALIDO, campo);
    }
}
