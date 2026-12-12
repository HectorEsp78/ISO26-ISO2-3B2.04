package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import es.uclm.esi.iso2.servidor.listasespera.IListaEsperaService;
import es.uclm.esi.iso2.servidor.listasespera.ListaEsperaException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU15 (Administrar listas de espera): convierten los campos recibidos
 * en llamadas a {@link IListaEsperaService} y su resultado en la línea de respuesta TCP (DEC-039).
 */
public final class OperacionesListasEspera {

    private OperacionesListasEspera() {
    }

    /** Registra en el manejador las operaciones de listas de espera. */
    public static void registrar(ManejadorPeticiones manejador, IListaEsperaService servicio) {
        manejador.registrar(ProtocoloListasEspera.LISTAR_ESPERA, a -> responder(4, a,
                () -> ProtocoloListasEspera.respuestaEntradas(servicio.buscarEntradas(new FiltroListaEsperaDTO(
                        entero(a.get(0), ProtocoloListasEspera.CAMPO_TIPO_PRUEBA),
                        prioridad(a.get(1)),
                        estado(a.get(2)),
                        a.get(3))))));

        manejador.registrar(ProtocoloListasEspera.REGISTRAR_ESPERA, a -> responder(3, a,
                () -> ProtocoloListasEspera.respuestaOk(servicio.registrarEntrada(new AltaListaEsperaRequestDTO(
                        largo(a.get(0), ProtocoloListasEspera.CAMPO_SOLICITUD),
                        prioridad(a.get(1)),
                        a.get(2))))));

        manejador.registrar(ProtocoloListasEspera.CAMBIAR_PRIORIDAD_ESPERA, a -> responder(3, a,
                () -> ProtocoloListasEspera.respuestaOk(servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(
                        idObligatorio(a.get(0)),
                        prioridad(a.get(1)),
                        a.get(2))))));

        manejador.registrar(ProtocoloListasEspera.CONSULTAR_HUECOS_ESPERA, a -> responder(4, a,
                () -> ProtocoloListasEspera.respuestaHuecos(servicio.consultarHuecos(
                        idObligatorio(a.get(0)),
                        enteroObligatorio(a.get(1), ProtocoloListasEspera.CAMPO_RECURSO),
                        fecha(a.get(2), ProtocoloListasEspera.CAMPO_DESDE),
                        fecha(a.get(3), ProtocoloListasEspera.CAMPO_HASTA)))));

        manejador.registrar(ProtocoloListasEspera.ASIGNAR_HUECO_ESPERA, a -> responder(4, a,
                () -> ProtocoloListasEspera.respuestaAsignacion(servicio.asignarHueco(new AsignarHuecoRequestDTO(
                        idObligatorio(a.get(0)),
                        entero(a.get(1), ProtocoloListasEspera.CAMPO_RECURSO),
                        fechaHora(a.get(2)),
                        entero(a.get(3), ProtocoloListasEspera.CAMPO_DURACION))))));

        manejador.registrar(ProtocoloListasEspera.RETIRAR_ESPERA, a -> responder(2, a,
                () -> ProtocoloListasEspera.respuestaOk(servicio.retirarEntrada(new RetirarEntradaRequestDTO(
                        idObligatorio(a.get(0)),
                        a.get(1))))));
    }

    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (ListaEsperaException e) {
            return ProtocoloListasEspera.respuestaError(e.codigo(), e.detalle());
        }
    }

    // ---- Conversión de campos ----

    private static long idObligatorio(String texto) {
        Long id = largo(texto, ProtocoloListasEspera.CAMPO_ID);
        if (id == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        return id;
    }

    private static int enteroObligatorio(String texto, String campo) {
        Integer valor = entero(texto, campo);
        if (valor == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        return valor;
    }

    private static Integer entero(String texto, String campo) {
        return convertir(texto, campo, Integer::valueOf);
    }

    private static Long largo(String texto, String campo) {
        return convertir(texto, campo, Long::valueOf);
    }

    private static LocalDate fecha(String texto, String campo) {
        return convertir(texto, campo, LocalDate::parse);
    }

    private static LocalDateTime fechaHora(String texto) {
        return convertir(texto, ProtocoloListasEspera.CAMPO_INICIO, LocalDateTime::parse);
    }

    private static Prioridad prioridad(String texto) {
        return convertir(texto, ProtocoloListasEspera.CAMPO_PRIORIDAD, Prioridad::valueOf);
    }

    private static EstadoListaEspera estado(String texto) {
        return convertir(texto, ProtocoloListasEspera.CAMPO_ESTADO, EstadoListaEspera::valueOf);
    }

    private static <T> T convertir(String texto, String campo, Function<String, T> conversion) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return conversion.apply(limpio);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
