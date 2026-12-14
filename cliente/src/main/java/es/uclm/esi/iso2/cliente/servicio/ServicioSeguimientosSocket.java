package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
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
 * Servicio de seguimientos que se comunica con el servidor mediante sockets TCP (DEC-039).
 */
public class ServicioSeguimientosSocket implements IServicioSeguimientos {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioSeguimientosSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioSeguimientosSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<TipoPrueba> listarTiposPruebaActivos() {
        return pedir(ProtocoloSolicitudes.peticionListarTiposActivos(), ProtocoloSolicitudes::tiposActivosDesdeCampos);
    }

    @Override
    public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
        return pedir(ProtocoloSeguimientos.peticionPrescribir(req), ProtocoloSeguimientos::seguimientoUnicoDesdeCampos);
    }

    @Override
    public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
        return pedir(ProtocoloSeguimientos.peticionBuscar(idMedico, filtro),
                ProtocoloSeguimientos::seguimientosDesdeCampos);
    }

    @Override
    public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
        return pedir(ProtocoloSeguimientos.peticionObtener(idMedico, idSeguimiento),
                ProtocoloSeguimientos::detalleDesdeCampos);
    }

    @Override
    public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
        return pedir(ProtocoloSeguimientos.peticionFinalizar(req), ProtocoloSeguimientos::seguimientoUnicoDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    private <T> T pedir(String peticion, Function<List<String>, T> conversion) {
        Respuesta respuesta = leer(peticion);
        try {
            return conversion.apply(respuesta.datos());
        } catch (RuntimeException e) {
            throw new ExcepcionServicioSeguimientos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    private Respuesta leer(String peticion) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioSeguimientos(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioSeguimientos(respuesta.codigo(), respuesta.detalle());
        }
        return respuesta;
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
                throw new ExcepcionServicioSeguimientos(CodigoError.RESPUESTA_NO_VALIDA, null);
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioSeguimientos(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
