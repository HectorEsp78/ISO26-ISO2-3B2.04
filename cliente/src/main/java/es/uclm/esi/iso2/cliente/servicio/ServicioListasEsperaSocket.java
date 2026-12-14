package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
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
 * Servicio de listas de espera que habla con el servidor por sockets TCP (DEC-039).
 */
public class ServicioListasEsperaSocket implements IServicioListasEspera {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioListasEsperaSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioListasEsperaSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return pedir(ProtocoloCitas.LISTAR_TIPOS_PRUEBA, ProtocoloCitas::tiposDesdeCampos);
    }

    @Override
    public List<Recurso> listarRecursos() {
        return pedir(ProtocoloCitas.LISTAR_RECURSOS, ProtocoloCitas::recursosDesdeCampos);
    }

    @Override
    public List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO filtro) {
        return pedir(ProtocoloListasEspera.peticionListar(filtro), ProtocoloListasEspera::entradasDesdeCampos);
    }

    @Override
    public EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req) {
        return pedir(ProtocoloListasEspera.peticionRegistrar(req), ProtocoloListasEspera::entradaUnicaDesdeCampos);
    }

    @Override
    public EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req) {
        return pedir(ProtocoloListasEspera.peticionCambiarPrioridad(req),
                ProtocoloListasEspera::entradaUnicaDesdeCampos);
    }

    @Override
    public List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta) {
        return pedir(ProtocoloListasEspera.peticionConsultarHuecos(idEntrada, idRecurso, desde, hasta),
                ProtocoloListasEspera::huecosDesdeCampos);
    }

    @Override
    public AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req) {
        return pedir(ProtocoloListasEspera.peticionAsignarHueco(req), ProtocoloListasEspera::asignacionDesdeCampos);
    }

    @Override
    public EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req) {
        return pedir(ProtocoloListasEspera.peticionRetirar(req), ProtocoloListasEspera::entradaUnicaDesdeCampos);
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
            throw new ExcepcionServicioListasEspera(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    private Respuesta leer(String peticion) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioListasEspera(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioListasEspera(respuesta.codigo(), respuesta.detalle());
        }
        return respuesta;
    }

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
            throw new ExcepcionServicioListasEspera(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
