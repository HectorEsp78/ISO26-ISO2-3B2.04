package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

/**
 * Servicio de roles y permisos (CU18) que se comunica con el servidor por sockets TCP (DEC-039).
 * Envuelve cada petición en el sobre de sesión de CU23 ({@link SesionCliente#envolver(String)}).
 */
public class ServicioRolesPermisosSocket implements IServicioRolesPermisos {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioRolesPermisosSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioRolesPermisosSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        return pedir(ProtocoloRolesPermisos.peticionBuscarUsuarios(filtro),
                ProtocoloRolesPermisos::usuariosDesdeCampos);
    }

    @Override
    public UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req) {
        return pedir(ProtocoloRolesPermisos.peticionRegistrarUsuario(req),
                ProtocoloRolesPermisos::usuarioUnicoDesdeCampos);
    }

    @Override
    public UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req) {
        return pedir(ProtocoloRolesPermisos.peticionModificarUsuario(req),
                ProtocoloRolesPermisos::usuarioUnicoDesdeCampos);
    }

    @Override
    public UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo) {
        return pedir(ProtocoloRolesPermisos.peticionCambiarEstado(idUsuario, activo),
                ProtocoloRolesPermisos::usuarioUnicoDesdeCampos);
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        return pedir(ProtocoloRolesPermisos.peticionListarCatalogo(),
                ProtocoloRolesPermisos::catalogoDesdeCampos);
    }

    @Override
    public PermisosRolDTO obtenerPermisosRol(Rol rol) {
        return pedir(ProtocoloRolesPermisos.peticionObtenerPermisosRol(rol),
                ProtocoloRolesPermisos::permisosRolDesdeCampos);
    }

    @Override
    public PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req) {
        return pedir(ProtocoloRolesPermisos.peticionActualizarPermisosRol(req),
                ProtocoloRolesPermisos::permisosRolDesdeCampos);
    }

    @Override
    public boolean comprobarPermiso(String idUsuario, String codigoPermiso) {
        try {
            pedir(ProtocoloRolesPermisos.peticionComprobarPermiso(idUsuario, codigoPermiso), datos -> Boolean.TRUE);
            return true;
        } catch (ExcepcionServicioRolesPermisos e) {
            if (e.codigo() == CodigoError.ACCESO_DENEGADO) {
                return false;
            }
            throw e;
        }
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    private <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioRolesPermisos(respuesta.codigo(), respuesta.detalle());
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    private String enviar(String peticion) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, puerto), tiempoEsperaMs);
            socket.setSoTimeout(tiempoEsperaMs);
            PrintWriter salida = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            salida.println(SesionCliente.envolver(peticion));
            String linea = entrada.readLine();
            if (linea == null) {
                throw new IOException("El servidor ha cerrado la conexión sin responder");
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioRolesPermisos(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
