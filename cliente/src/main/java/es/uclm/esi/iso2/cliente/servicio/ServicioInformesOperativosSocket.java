package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * Servicio de informes operativos que habla con el servidor por sockets TCP (DEC-039, DEC-057 y DEC-127).
 * Abre una conexión por petición; si no puede conectar o el servidor no responde a tiempo, lanza
 * {@link CodigoError#SIN_CONEXION}.
 */
public class ServicioInformesOperativosSocket implements ServicioInformesOperativos {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioInformesOperativosSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioInformesOperativosSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<Recurso> listarRecursos() {
        return pedir(ProtocoloCitas.LISTAR_RECURSOS, ProtocoloCitas::recursosDesdeCampos);
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return pedir(ProtocoloCitas.LISTAR_TIPOS_PRUEBA, ProtocoloCitas::tiposDesdeCampos);
    }

    @Override
    public List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso) {
        return pedir(ProtocoloInformesOperativos.peticion(
                        ProtocoloInformesOperativos.INFORME_OCUPACION, desde, hasta, idRecurso),
                ProtocoloInformesOperativos::ocupacionDesdeCampos);
    }

    @Override
    public List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return pedir(ProtocoloInformesOperativos.peticion(
                        ProtocoloInformesOperativos.INFORME_ESPERAS, desde, hasta, idTipoPrueba),
                ProtocoloInformesOperativos::esperasDesdeCampos);
    }

    @Override
    public List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return pedir(ProtocoloInformesOperativos.peticion(
                        ProtocoloInformesOperativos.INFORME_CANCELACIONES, desde, hasta, idTipoPrueba),
                ProtocoloInformesOperativos::cancelacionesDesdeCampos);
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
            throw new ExcepcionServicioInformesOperativos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioInformesOperativos(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioInformesOperativos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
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
            throw new ExcepcionServicioInformesOperativos(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
