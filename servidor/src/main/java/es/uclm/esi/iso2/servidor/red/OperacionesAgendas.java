package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.servidor.agendas.AgendaException;
import es.uclm.esi.iso2.servidor.agendas.IAgendaService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU14 (DEC-120): convierten los campos recibidos en llamadas a
 * {@link IAgendaService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato (un número es un número, una fecha es una fecha). Un campo
 * vacío llega al servicio como {@code null}, y es el servicio quien decide si es obligatorio.</p>
 */
public final class OperacionesAgendas {

    private OperacionesAgendas() {
    }

    /** Registra en el manejador las operaciones de agendas. */
    public static void registrar(ManejadorPeticiones manejador, IAgendaService servicio) {
        manejador.registrar(ProtocoloAgendas.CREAR_AGENDA, a -> responder(5, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.crearAgenda(new DatosAgenda(
                        entero(a.get(0), ProtocoloAgendas.CAMPO_RECURSO),
                        fecha(a.get(1), ProtocoloAgendas.CAMPO_FECHA),
                        hora(a.get(2), ProtocoloAgendas.CAMPO_APERTURA),
                        hora(a.get(3), ProtocoloAgendas.CAMPO_CIERRE),
                        a.get(4))))));

        manejador.registrar(ProtocoloAgendas.BUSCAR_AGENDA, a -> responder(2, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.buscarAgenda(
                        entero(a.get(0), ProtocoloAgendas.CAMPO_RECURSO),
                        fecha(a.get(1), ProtocoloAgendas.CAMPO_FECHA)))));

        manejador.registrar(ProtocoloAgendas.BUSCAR_AGENDAS, a -> responder(3, a,
                () -> ProtocoloAgendas.respuestaAgendas(servicio.buscarAgendas(
                        entero(a.get(0), ProtocoloAgendas.CAMPO_RECURSO),
                        fecha(a.get(1), ProtocoloAgendas.CAMPO_DESDE),
                        fecha(a.get(2), ProtocoloAgendas.CAMPO_HASTA)))));

        manejador.registrar(ProtocoloAgendas.CERRAR_AGENDA, a -> responder(1, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.cerrarAgenda(id(a.get(0))))));

        manejador.registrar(ProtocoloAgendas.ELIMINAR_AGENDA, a -> responder(1, a, () -> {
            servicio.eliminarAgenda(id(a.get(0)));
            return ProtocoloAgendas.respuestaOk();
        }));

        manejador.registrar(ProtocoloAgendas.ANADIR_FRANJA, a -> responder(5, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.anadirFranja(id(a.get(0)),
                        datosFranja(a, 1)))));

        manejador.registrar(ProtocoloAgendas.MODIFICAR_FRANJA, a -> responder(6, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.modificarFranja(id(a.get(0)), id(a.get(1)),
                        datosFranja(a, 2)))));

        manejador.registrar(ProtocoloAgendas.BLOQUEAR_FRANJA, a -> responder(3, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.bloquearFranja(id(a.get(0)), id(a.get(1)),
                        a.get(2)))));

        manejador.registrar(ProtocoloAgendas.DESBLOQUEAR_FRANJA, a -> responder(2, a,
                () -> ProtocoloAgendas.respuestaOk(servicio.desbloquearFranja(id(a.get(0)), id(a.get(1))))));

        manejador.registrar(ProtocoloAgendas.CONSULTAR_DISPONIBILIDAD, a -> responder(3, a,
                () -> ProtocoloAgendas.respuestaAgendas(servicio.consultarDisponibilidad(
                        entero(a.get(0), ProtocoloAgendas.CAMPO_RECURSO),
                        fecha(a.get(1), ProtocoloAgendas.CAMPO_DESDE),
                        fecha(a.get(2), ProtocoloAgendas.CAMPO_HASTA)))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link AgendaException} en {@code ERROR;<código>[;<detalle>]}.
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
        } catch (AgendaException e) {
            return ProtocoloAgendas.respuestaError(e.codigo(), e.detalle());
        }
    }

    // ---- Conversión de campos ----

    private static DatosFranja datosFranja(List<String> a, int desde) {
        return new DatosFranja(
                hora(a.get(desde), ProtocoloAgendas.CAMPO_INICIO),
                hora(a.get(desde + 1), ProtocoloAgendas.CAMPO_FIN),
                estado(a.get(desde + 2)),
                a.get(desde + 3));
    }

    private static Integer entero(String texto, String campo) {
        return convertir(texto, campo, Integer::valueOf);
    }

    private static long id(String texto) {
        Long id = convertir(texto, ProtocoloAgendas.CAMPO_ID, Long::valueOf);
        if (id == null) {
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_ID);
        }
        return id;
    }

    private static LocalDate fecha(String texto, String campo) {
        return convertir(texto, campo, LocalDate::parse);
    }

    private static LocalTime hora(String texto, String campo) {
        return convertir(texto, campo, LocalTime::parse);
    }

    private static EstadoFranja estado(String texto) {
        return convertir(texto, ProtocoloAgendas.CAMPO_ESTADO, EstadoFranja::valueOf);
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
            throw new AgendaException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
