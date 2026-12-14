package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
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
import java.util.Map;
import java.util.function.Function;

/**
 * Servicio de operaciones en curso que habla con el servidor por sockets TCP (DEC-039, DEC-057 y
 * DEC-114). Abre una conexión por petición; si no puede conectar o el servidor no responde a
 * tiempo, lanza {@link CodigoError#SIN_CONEXION}.
 */
public class ServicioOperacionesSocket implements ServicioOperaciones {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioOperacionesSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioOperacionesSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public OperacionEnCurso guardar(String idUsuario, Long id, TipoOperacion tipo, Map<String, String> datos) {
        return pedir(ProtocoloOperaciones.peticionGuardar(idUsuario, id, tipo, datos),
                ProtocoloOperaciones::operacionDesdeCampos);
    }

    @Override
    public OperacionEnCurso recuperar(String idUsuario, long id) {
        return pedir(ProtocoloOperaciones.peticionRecuperar(idUsuario, id), ProtocoloOperaciones::operacionDesdeCampos);
    }

    @Override
    public List<ResumenOperacion> listar(String idUsuario, TipoOperacion tipo) {
        return pedir(ProtocoloOperaciones.peticionListar(idUsuario, tipo), ProtocoloOperaciones::listaDesdeCampos);
    }

    @Override
    public OperacionEnCurso confirmar(String idUsuario, long id) {
        return pedir(ProtocoloOperaciones.peticionConfirmar(idUsuario, id), ProtocoloOperaciones::operacionDesdeCampos);
    }

    @Override
    public OperacionEnCurso descartar(String idUsuario, long id) {
        return pedir(ProtocoloOperaciones.peticionDescartar(idUsuario, id), ProtocoloOperaciones::operacionDesdeCampos);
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
            throw new ExcepcionServicioOperaciones(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioOperaciones(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioOperaciones(CodigoError.RESPUESTA_NO_VALIDA, null, e);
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
            salida.println(SesionCliente.envolver(peticion));
            String linea = entrada.readLine();
            if (linea == null) {
                throw new IOException("El servidor ha cerrado la conexión sin responder");
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioOperaciones(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
