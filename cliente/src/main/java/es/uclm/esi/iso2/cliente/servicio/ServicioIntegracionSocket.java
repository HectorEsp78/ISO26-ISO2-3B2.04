package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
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
 * Servicio de integración que habla con el servidor por sockets TCP (DEC-039, DEC-057 y DEC-156).
 * Abre una conexión por petición; si no puede conectar o el servidor no responde a tiempo, lanza
 * {@link CodigoError#SIN_CONEXION}.
 */
public class ServicioIntegracionSocket implements ServicioIntegracion {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioIntegracionSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioIntegracionSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<SistemaExterno> sistemas() {
        return pedir(ProtocoloIntegracion.peticionListar(), ProtocoloIntegracion::sistemasDesdeCampos);
    }

    @Override
    public SistemaExterno crear(String nombre, TipoSistemaExterno tipo, String direccion) {
        return pedir(ProtocoloIntegracion.peticionCrear(nombre, tipo, direccion), ProtocoloIntegracion::sistemaDesdeCampos);
    }

    @Override
    public SistemaExterno modificar(int id, String nombre, TipoSistemaExterno tipo, String direccion) {
        return pedir(ProtocoloIntegracion.peticionModificar(id, nombre, tipo, direccion),
                ProtocoloIntegracion::sistemaDesdeCampos);
    }

    @Override
    public SistemaExterno cambiarEstado(int id, boolean activo) {
        return pedir(ProtocoloIntegracion.peticionCambiarEstado(id, activo), ProtocoloIntegracion::sistemaDesdeCampos);
    }

    @Override
    public PruebaConexion probarConexion(int id) {
        return pedir(ProtocoloIntegracion.peticionProbarConexion(id), ProtocoloIntegracion::pruebaDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /** Envía la petición, interpreta la respuesta y convierte los datos con {@code lector}. */
    private <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioIntegracion(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioIntegracion(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioIntegracion(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    /** Envía una petición y devuelve la línea de respuesta. */
    String enviar(String peticion) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, puerto), tiempoEsperaMs);
            socket.setSoTimeout(tiempoEsperaMs);
            PrintWriter salida = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            salida.println(peticion);
            String linea = entrada.readLine();
            if (linea == null) {
                throw new IOException("El servidor ha cerrado la conexión sin responder");
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioIntegracion(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
