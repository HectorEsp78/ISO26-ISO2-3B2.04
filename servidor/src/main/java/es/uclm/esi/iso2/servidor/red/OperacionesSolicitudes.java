package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU06 (DEC-084): convierten los campos recibidos en llamadas a
 * {@link ISolicitudService} y {@link ICatalogoPruebas} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato (un número es un número, una fecha es una fecha). Un
 * campo vacío llega al servicio como {@code null} o {@code 0}, y es el servicio quien decide si
 * es obligatorio.</p>
 */
public final class OperacionesSolicitudes {

    private OperacionesSolicitudes() {
    }

    /** Registra en el manejador las operaciones de solicitudes. */
    public static void registrar(ManejadorPeticiones manejador, ISolicitudService servicio,
            ICatalogoPruebas catalogo) {
        manejador.registrar(ProtocoloSolicitudes.CREAR_SOLICITUD, a -> responder(6, a,
                () -> ProtocoloSolicitudes.respuestaOk(servicio.crearSolicitud(a.get(0),
                        new DatosSolicitud(a.get(1), tipo(a.get(2)), a.get(3), a.get(4),
                                prioridad(a.get(5)))))));

        // DEC-083: obtenerSolicitud no recibe el médico. El campo se mantiene en el protocolo
        // (DEC-084) para que CU23 pueda autorizar la consulta cuando exista la sesión.
        manejador.registrar(ProtocoloSolicitudes.OBTENER_SOLICITUD, a -> responder(2, a,
                () -> ProtocoloSolicitudes.respuestaOk(servicio.obtenerSolicitud(id(a.get(1))))));

        manejador.registrar(ProtocoloSolicitudes.BUSCAR_SOLICITUDES, a -> responder(5, a,
                () -> ProtocoloSolicitudes.respuestaSolicitudes(servicio.buscarSolicitudes(a.get(0),
                        new FiltroSolicitudes(a.get(1), estado(a.get(2)),
                                fecha(a.get(3), ProtocoloSolicitudes.CAMPO_DESDE),
                                fecha(a.get(4), ProtocoloSolicitudes.CAMPO_HASTA))))));

        manejador.registrar(ProtocoloSolicitudes.LISTAR_TIPOS_PRUEBA_ACTIVOS, a -> responder(0, a,
                () -> ProtocoloSolicitudes.respuestaTiposActivos(catalogo.listarTiposPruebaActivos())));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link SolicitudException} en {@code ERROR;<código>;<detalle>}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (SolicitudException e) {
            return ProtocoloSolicitudes.respuestaError(e.codigo(), e.detalle());
        }
    }

    // ---- Conversión de campos ----

    private static int tipo(String texto) {
        Integer id = convertir(texto, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, Integer::valueOf);
        return id == null ? 0 : id;
    }

    private static long id(String texto) {
        Long id = convertir(texto, ProtocoloSolicitudes.CAMPO_ID, Long::valueOf);
        if (id == null) {
            throw new SolicitudException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_ID);
        }
        return id;
    }

    private static LocalDate fecha(String texto, String campo) {
        return convertir(texto, campo, LocalDate::parse);
    }

    private static EstadoSolicitud estado(String texto) {
        return convertir(texto, ProtocoloSolicitudes.CAMPO_ESTADO, EstadoSolicitud::valueOf);
    }

    private static Prioridad prioridad(String texto) {
        return convertir(texto, ProtocoloSolicitudes.CAMPO_PRIORIDAD, Prioridad::valueOf);
    }

    /** Campo vacío → {@code null}; mal formado → {@code CAMPO_NO_VALIDO} con el nombre del campo. */
    private static <T> T convertir(String texto, String campo, Function<String, T> conversion) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return conversion.apply(limpio);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new SolicitudException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
