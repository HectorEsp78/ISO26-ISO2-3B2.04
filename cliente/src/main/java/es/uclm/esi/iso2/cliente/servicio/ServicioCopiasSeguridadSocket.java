package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;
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
 * Servicio de copias de seguridad que habla con el servidor por sockets TCP (DEC-039, DEC-057 y DEC-167).
 * Abre una conexión por petición y la envía dentro del sobre de la sesión de CU23 si la hay
 * ({@link SesionCliente#envolver(String)}). Si no puede conectar o el servidor no responde a tiempo, lanza
 * {@link CodigoError#SIN_CONEXION}.
 *
 * <p>Crear una copia espera la respuesta hasta {@link #TIEMPO_ESPERA_CREAR_MS} (11 minutos), un minuto más
 * que el límite del volcado en el servidor, para recibir siempre su respuesta (correcta o
 * {@code TIEMPO_AGOTADO}). Listar usa los 5 segundos de siempre.</p>
 */
public class ServicioCopiasSeguridadSocket implements ServicioCopiasSeguridad {

    public static final int TIEMPO_ESPERA_MS = 5000;
    public static final int TIEMPO_ESPERA_CREAR_MS = 11 * 60 * 1000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;
    private final int tiempoEsperaCrearMs;

    public ServicioCopiasSeguridadSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS, TIEMPO_ESPERA_CREAR_MS);
    }

    /**
     * @param tiempoEsperaMs      tiempo para conectar y para la respuesta de la lista
     * @param tiempoEsperaCrearMs tiempo para la respuesta de crear una copia
     */
    public ServicioCopiasSeguridadSocket(String host, int puerto, int tiempoEsperaMs, int tiempoEsperaCrearMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
        this.tiempoEsperaCrearMs = tiempoEsperaCrearMs;
    }

    @Override
    public List<CopiaSeguridad> copias() {
        return pedir(ProtocoloCopiasSeguridad.peticionListar(), tiempoEsperaMs,
                ProtocoloCopiasSeguridad::listaDesdeCampos);
    }

    @Override
    public CopiaSeguridad crearCopia() {
        return pedir(ProtocoloCopiasSeguridad.peticionCrear(), tiempoEsperaCrearMs,
                ProtocoloCopiasSeguridad::copiaDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /** Envía la petición, interpreta la respuesta y convierte los datos con {@code lector}. */
    private <T> T pedir(String peticion, int esperaRespuestaMs, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion, esperaRespuestaMs));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioCopiasSeguridad(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw ExcepcionServicioCopiasSeguridad.desdeRespuesta(respuesta.codigo(), respuesta.detalle());
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioCopiasSeguridad(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    /** Envía una petición y devuelve la línea de respuesta. */
    private String enviar(String peticion, int esperaRespuestaMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, puerto), tiempoEsperaMs);
            socket.setSoTimeout(esperaRespuestaMs);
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
            throw new ExcepcionServicioCopiasSeguridad(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
